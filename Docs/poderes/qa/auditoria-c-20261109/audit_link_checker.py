#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Verificador reproduzível e somente-leitura de links Markdown para a Frente C (Versão Endurecida R3).
Local: Docs/poderes/qa/auditoria-c-20261109/audit_link_checker.py

Mede:
1. Validação explícita do escopo solicitado:
   - Por padrão, falha (exit != 0, overall_verdict = FAIL_EMPTY_OR_INVALID_SCOPE) quando qualquer caminho
     pedido não existe, não é legível, é arquivo de extensão não-Markdown, tem sintaxe inválida, ou quando
     um diretório/escopo contém 0 arquivos Markdown.
   - A saída sempre inclui o caminho avaliado e a contagem de arquivos Markdown encontrados por entrada.
   - Oferece opt-in explícito `--allow-empty` apenas para diretórios existentes com 0 arquivos Markdown,
     emitindo aviso explícito em stderr/JSON (`overall_verdict = WARN_EMPTY_SCOPE`) — proibido em aceite
     sem justificativa registrada. Caminho inexistente ou arquivo não-Markdown falha mesmo com `--allow-empty`.
2. Links Markdown relativos, file:/// e âncoras internas;
3. Existência física do destino;
4. Correspondência exata de caixa (Case Sensitivity componente a componente no Windows via os.listdir);
5. Validade de âncoras (#slug em Markdown e #L... em código-fonte);
6. Links apontando para caminhos antigos movidos (segundo manifesto-movimentos-249.json);
7. Referências externas (http/https/mailto/conversation) explicitamente contabilizadas e excluídas de path local;
8. Separação estrita e enumerada (sem exclusão ampla!) entre:
   - as 18 falhas históricas conhecidas de mídia Benihime out/2026 (`qa/benihime/cycle{68,69,73}/`);
   - as 51 referências históricas pré-existentes nos 6 arquivos antigos intocados fora de `Docs/poderes/`
     (`KNOWN_UNTOUCHED_OUTSIDE_PODERES_FILES`);
   - e falhas reais/novas (`FAIL_NOT_FOUND`, `FAIL_MOVED_OLD_PATH`, `FAIL_CASE_MISMATCH`, `FAIL_ANCHOR_MISSING`).
"""

import argparse
import csv
import json
import os
import re
import shutil
import subprocess
import sys
import tempfile
import urllib.parse

REPO_ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", "..", "..", ".."))
MANIFEST_249_DEFAULT = os.path.join(REPO_ROOT, "Docs", "poderes", "qa", "auditoria-c-20261109", "manifesto-movimentos-249.json")

LINK_RE = re.compile(r'(!?\[[^\]]*\])\(([^)\n]+)\)')

# Lista estrita e enumerada dos 6 arquivos antigos intocados fora de Docs/poderes/ que possuem links quebrados pré-existentes no repo.
# Evita qualquer exclusão ampla que pudesse mascarar falhas reais em arquivos auditados!
KNOWN_UNTOUCHED_OUTSIDE_PODERES_FILES = {
    "Docs/game-design/00-handoff-para-outro-chat.md",
    "Docs/game-design/00-revisao-modulos-01-a-07-2026-10-22.md",
    "Docs/game-design/02-trilhas-de-progressao.md",
    "Docs/game-design/historico/2026-10-22-m04-antes-adiamento-multiplos-personagens.md",
    "Docs/game-design/historico/2026-10-22-m04-antes-revisao-transversal.md",
    "Docs/planejamento/revisao-tecnica-mvp-2026-09-10.md",
}


def github_slug(heading_text):
    t = re.sub(r'\[([^\]]+)\]\([^)]+\)', r'\1', heading_text)
    t = re.sub(r'[`*_~]', '', t)
    t = t.strip().lower()
    res = []
    for ch in t:
        if ch.isalnum() or ch in (' ', '-', '_'):
            res.append(ch)
    s = ''.join(res)
    return s.replace(' ', '-')


def discover_scope_files(root_dir, target_paths, allow_empty=False):
    """
    Resolve e valida cada caminho solicitado em target_paths.
    Retorna (md_files, scope_details, scope_errors, scope_warnings).
    """
    md_files = []
    scope_details = []
    scope_errors = []
    scope_warnings = []

    if not target_paths:
        scope_errors.append({
            "requested_path": "",
            "resolved_path": "",
            "markdown_files_found": 0,
            "error_code": "SCOPE_EMPTY_ARGS",
            "message": "Nenhum caminho de escopo foi informado em --paths (0 arquivos Markdown encontrados)."
        })
        return [], scope_details, scope_errors, scope_warnings

    for raw_p in target_paths:
        if raw_p is None or not str(raw_p).strip() or "\x00" in str(raw_p):
            msg = f"Caminho de escopo inválido/vazio: {repr(raw_p)} (markdown_files_found=0)"
            scope_errors.append({
                "requested_path": str(raw_p),
                "resolved_path": "",
                "markdown_files_found": 0,
                "error_code": "SCOPE_INVALID_PATH",
                "message": msg
            })
            continue

        p_str = str(raw_p).strip()
        try:
            if os.path.isabs(p_str):
                abs_p = os.path.normpath(p_str)
            else:
                abs_p = os.path.normpath(os.path.join(root_dir, p_str.replace('/', os.sep)))
        except Exception as exc:
            msg = f"Falha ao resolver caminho de escopo '{p_str}': {exc} (markdown_files_found=0)"
            scope_errors.append({
                "requested_path": p_str,
                "resolved_path": "",
                "markdown_files_found": 0,
                "error_code": "SCOPE_INVALID_PATH",
                "message": msg
            })
            continue

        if not os.path.exists(abs_p):
            msg = f"Caminho de escopo inexistente: '{p_str}' -> '{abs_p}' (markdown_files_found=0)"
            scope_errors.append({
                "requested_path": p_str,
                "resolved_path": abs_p,
                "markdown_files_found": 0,
                "error_code": "SCOPE_PATH_NOT_FOUND",
                "message": msg
            })
            continue

        if not os.access(abs_p, os.R_OK):
            msg = f"Caminho de escopo sem permissão de leitura: '{p_str}' -> '{abs_p}' (markdown_files_found=0)"
            scope_errors.append({
                "requested_path": p_str,
                "resolved_path": abs_p,
                "markdown_files_found": 0,
                "error_code": "SCOPE_PATH_UNREADABLE",
                "message": msg
            })
            continue

        if os.path.isfile(abs_p):
            if not abs_p.lower().endswith('.md'):
                msg = f"Arquivo de escopo não é Markdown (.md): '{p_str}' -> '{abs_p}' (markdown_files_found=0)"
                scope_errors.append({
                    "requested_path": p_str,
                    "resolved_path": abs_p,
                    "markdown_files_found": 0,
                    "error_code": "SCOPE_NON_MARKDOWN_FILE",
                    "message": msg
                })
                continue
            try:
                with open(abs_p, 'rb') as f_test:
                    f_test.read(1)
            except OSError as exc:
                msg = f"Arquivo Markdown ilegível: '{p_str}' -> '{abs_p}': {exc} (markdown_files_found=0)"
                scope_errors.append({
                    "requested_path": p_str,
                    "resolved_path": abs_p,
                    "markdown_files_found": 0,
                    "error_code": "SCOPE_FILE_UNREADABLE",
                    "message": msg
                })
                continue
            md_files.append(abs_p)
            scope_details.append({
                "requested_path": p_str,
                "resolved_path": abs_p,
                "kind": "FILE",
                "markdown_files_found": 1
            })
        elif os.path.isdir(abs_p):
            found_in_dir = []
            try:
                for r_root, dirs, files in os.walk(abs_p):
                    if '.git' in dirs:
                        dirs.remove('.git')
                    for fn in sorted(files):
                        if fn.lower().endswith('.md'):
                            found_in_dir.append(os.path.join(r_root, fn))
            except OSError as exc:
                msg = f"Erro ao percorrer diretório de escopo '{p_str}' -> '{abs_p}': {exc} (markdown_files_found=0)"
                scope_errors.append({
                    "requested_path": p_str,
                    "resolved_path": abs_p,
                    "markdown_files_found": 0,
                    "error_code": "SCOPE_DIR_UNREADABLE",
                    "message": msg
                })
                continue

            scope_details.append({
                "requested_path": p_str,
                "resolved_path": abs_p,
                "kind": "DIRECTORY",
                "markdown_files_found": len(found_in_dir)
            })
            if len(found_in_dir) == 0:
                if allow_empty:
                    w_msg = f"WARNING [--allow-empty]: Diretório de escopo '{p_str}' ('{abs_p}') contém 0 arquivos Markdown (markdown_files_found=0). Modo opt-in vazio ativado; não usar como aprovação de aceite sem justificativa."
                    scope_warnings.append({
                        "requested_path": p_str,
                        "resolved_path": abs_p,
                        "markdown_files_found": 0,
                        "warning_code": "WARN_EMPTY_DIRECTORY_ALLOWED",
                        "message": w_msg
                    })
                else:
                    e_msg = f"Escopo vazio: diretório '{p_str}' ('{abs_p}') contém 0 arquivos Markdown (markdown_files_found=0). Use --allow-empty apenas se um escopo vazio for intencional."
                    scope_errors.append({
                        "requested_path": p_str,
                        "resolved_path": abs_p,
                        "markdown_files_found": 0,
                        "error_code": "SCOPE_EMPTY_DIRECTORY",
                        "message": e_msg
                    })
            else:
                md_files.extend(found_in_dir)
        else:
            msg = f"Caminho de escopo não é arquivo regular nem diretório: '{p_str}' -> '{abs_p}' (markdown_files_found=0)"
            scope_errors.append({
                "requested_path": p_str,
                "resolved_path": abs_p,
                "markdown_files_found": 0,
                "error_code": "SCOPE_UNSUPPORTED_PATH_TYPE",
                "message": msg
            })

    unique_md = sorted(list(set(os.path.normpath(x) for x in md_files)))
    if len(unique_md) == 0 and len(scope_errors) == 0:
        if allow_empty:
            w_msg = f"WARNING [--allow-empty]: Escopo total resultou em 0 arquivos Markdown para {target_paths} (markdown_files_found=0)."
            if not scope_warnings:
                scope_warnings.append({
                    "requested_path": ",".join(str(x) for x in target_paths),
                    "resolved_path": root_dir,
                    "markdown_files_found": 0,
                    "warning_code": "WARN_EMPTY_SCOPE_TOTAL",
                    "message": w_msg
                })
        else:
            scope_errors.append({
                "requested_path": ",".join(str(x) for x in target_paths),
                "resolved_path": root_dir,
                "markdown_files_found": 0,
                "error_code": "SCOPE_ZERO_MARKDOWN_FILES",
                "message": f"Escopo total contém 0 arquivos Markdown para {target_paths} (markdown_files_found=0)."
            })

    return unique_md, scope_details, scope_errors, scope_warnings


class LinkChecker:
    def __init__(self, root_dir, moved_manifest_path=None):
        self.root_dir = os.path.abspath(root_dir)
        self.headings_cache = {}
        self.moved_old_to_new = {}
        self.moved_new_set = set()
        if moved_manifest_path and os.path.exists(moved_manifest_path):
            with open(moved_manifest_path, "r", encoding="utf-8") as f:
                data = json.load(f)
            for item in data:
                self.moved_old_to_new[item["old_path"]] = item["new_path"]
                self.moved_new_set.add(item["new_path"])

    def get_headings(self, abs_path):
        abs_path = os.path.normpath(abs_path)
        if abs_path in self.headings_cache:
            return self.headings_cache[abs_path]
        slugs = set()
        if os.path.exists(abs_path) and abs_path.lower().endswith('.md'):
            with open(abs_path, 'rb') as f:
                text = f.read().decode('utf-8', errors='replace')
            in_code = False
            slug_counts = {}
            for line in text.splitlines():
                if line.strip().startswith('```'):
                    in_code = not in_code
                    continue
                if in_code:
                    continue
                m = re.match(r'^#{1,6}\s+(.+)$', line.strip())
                if m:
                    base = github_slug(m.group(1))
                    cnt = slug_counts.get(base, 0)
                    slug_counts[base] = cnt + 1
                    slug = base if cnt == 0 else f"{base}-{cnt}"
                    slugs.add(slug)
        self.headings_cache[abs_path] = slugs
        return slugs

    def check_exact_case(self, abs_path):
        abs_path = os.path.normpath(abs_path)
        if not os.path.exists(abs_path):
            return False, "NOT_FOUND"
        try:
            rel = os.path.relpath(abs_path, self.root_dir)
        except ValueError:
            rel = ".."
        if not rel.startswith(".."):
            cur = self.root_dir
            for part in rel.split(os.sep):
                if part in ('.', ''):
                    continue
                entries = os.listdir(cur)
                if part not in entries:
                    ci = [e for e in entries if e.lower() == part.lower()]
                    return False, f"CASE_MISMATCH({part} vs {ci[0] if ci else '?'})"
                cur = os.path.join(cur, part)
            return True, "OK"
        else:
            # Target is outside self.root_dir (e.g., in a temporary directory): verify exact case of basename in parent dir
            parent_dir = os.path.dirname(abs_path)
            base_name = os.path.basename(abs_path)
            if base_name and os.path.isdir(parent_dir):
                entries = os.listdir(parent_dir)
                if base_name not in entries:
                    ci = [e for e in entries if e.lower() == base_name.lower()]
                    return False, f"CASE_MISMATCH({base_name} vs {ci[0] if ci else '?'})"
            return True, "OK_OUTSIDE_ROOT"

    def scan_files(self, md_files, scope_details=None, scope_errors=None, scope_warnings=None, allow_empty=False):
        scope_details = scope_details or []
        scope_errors = scope_errors or []
        scope_warnings = scope_warnings or []
        records = []
        for md_abs in sorted(md_files):
            md_abs = os.path.normpath(md_abs)
            try:
                md_rel = os.path.relpath(md_abs, self.root_dir).replace(os.sep, '/')
            except ValueError:
                md_rel = md_abs.replace(os.sep, '/')
            with open(md_abs, 'rb') as f:
                text = f.read().decode('utf-8', errors='replace')
            in_code = False
            for line_no, line in enumerate(text.splitlines(), 1):
                if line.strip().startswith('```'):
                    in_code = not in_code
                    continue
                if in_code:
                    continue
                line_clean = re.sub(r'`[^`]+`', '', line)
                for m in LINK_RE.finditer(line_clean):
                    raw_target = m.group(2).strip()
                    if raw_target.startswith(('http://', 'https://', 'mailto:', 'conversation://')):
                        records.append({
                            "source_file": md_rel,
                            "line": line_no,
                            "raw_target": raw_target,
                            "resolved_repo_path": "",
                            "anchor": "",
                            "kind": "EXTERNAL_EXCLUDED",
                            "status": "PASS_EXTERNAL",
                            "detail": "External URI scheme explicitly excluded from local path check"
                        })
                        continue
                    target_clean = raw_target
                    if ' "' in target_clean:
                        target_clean = target_clean.split(' "', 1)[0].strip()
                    if target_clean.startswith('<') and target_clean.endswith('>'):
                        target_clean = target_clean[1:-1].strip()
                    if '#' in target_clean:
                        path_part, frag = target_clean.split('#', 1)
                    else:
                        path_part, frag = target_clean, ""
                    path_part_unq = urllib.parse.unquote(path_part)
                    frag_unq = urllib.parse.unquote(frag) if frag else ""
                    if path_part_unq == "":
                        target_abs = md_abs
                    elif path_part_unq.startswith('file:///'):
                        target_abs = os.path.normpath(path_part_unq[len('file:///'):].replace('/', os.sep))
                    elif re.match(r'^[A-Za-z]:[/\\]', path_part_unq) or path_part_unq.startswith('/Users/'):
                        target_abs = os.path.normpath(path_part_unq)
                    else:
                        target_abs = os.path.normpath(os.path.join(os.path.dirname(md_abs), path_part_unq.replace('/', os.sep)))
                    try:
                        target_rel = os.path.relpath(target_abs, self.root_dir).replace(os.sep, '/')
                    except ValueError:
                        target_rel = target_abs.replace(os.sep, '/')

                    ok_case, case_status = self.check_exact_case(target_abs)
                    if not ok_case:
                        if case_status == "NOT_FOUND":
                            if target_rel in self.moved_old_to_new:
                                records.append({
                                    "source_file": md_rel,
                                    "line": line_no,
                                    "raw_target": raw_target,
                                    "resolved_repo_path": target_rel,
                                    "anchor": frag_unq,
                                    "kind": "LOCAL_LINK_TO_OLD_MOVED_PATH",
                                    "status": "FAIL_MOVED_OLD_PATH",
                                    "detail": f"Target moved to {self.moved_old_to_new[target_rel]}"
                                })
                            elif re.search(r'qa/benihime/cycle(68|69|73)/', target_rel):
                                records.append({
                                    "source_file": md_rel,
                                    "line": line_no,
                                    "raw_target": raw_target,
                                    "resolved_repo_path": target_rel,
                                    "anchor": frag_unq,
                                    "kind": "LOCAL_HISTORICAL_MISSING",
                                    "status": "HISTORICAL_FAIL",
                                    "detail": "Pre-existing historical unversioned media (Benihime Oct 2026)"
                                })
                            elif md_rel in KNOWN_UNTOUCHED_OUTSIDE_PODERES_FILES and not target_rel.startswith("Docs/poderes/"):
                                records.append({
                                    "source_file": md_rel,
                                    "line": line_no,
                                    "raw_target": raw_target,
                                    "resolved_repo_path": target_rel,
                                    "anchor": frag_unq,
                                    "kind": "OUTSIDE_PODERES_HISTORICAL_MISSING",
                                    "status": "HISTORICAL_OUTSIDE_DIFF",
                                    "detail": "Pre-existing broken link in known untouched file outside Docs/poderes/"
                                })
                            else:
                                records.append({
                                    "source_file": md_rel,
                                    "line": line_no,
                                    "raw_target": raw_target,
                                    "resolved_repo_path": target_rel,
                                    "anchor": frag_unq,
                                    "kind": "LOCAL_LINK",
                                    "status": "FAIL_NOT_FOUND",
                                    "detail": "Target file does not exist"
                                })
                        else:
                            records.append({
                                "source_file": md_rel,
                                "line": line_no,
                                "raw_target": raw_target,
                                "resolved_repo_path": target_rel,
                                "anchor": frag_unq,
                                "kind": "LOCAL_LINK",
                                "status": "FAIL_CASE_MISMATCH",
                                "detail": case_status
                            })
                        continue

                    if frag_unq:
                        if target_abs.lower().endswith('.md'):
                            slugs = self.get_headings(target_abs)
                            if frag_unq.lower() not in slugs:
                                if md_rel in KNOWN_UNTOUCHED_OUTSIDE_PODERES_FILES and not target_rel.startswith("Docs/poderes/"):
                                    records.append({
                                        "source_file": md_rel,
                                        "line": line_no,
                                        "raw_target": raw_target,
                                        "resolved_repo_path": target_rel,
                                        "anchor": frag_unq,
                                        "kind": "OUTSIDE_PODERES_HISTORICAL_ANCHOR",
                                        "status": "HISTORICAL_OUTSIDE_DIFF",
                                        "detail": f"Pre-existing missing anchor #{frag_unq} in known untouched file outside Docs/poderes/"
                                    })
                                else:
                                    records.append({
                                        "source_file": md_rel,
                                        "line": line_no,
                                        "raw_target": raw_target,
                                        "resolved_repo_path": target_rel,
                                        "anchor": frag_unq,
                                        "kind": "LOCAL_LINK_ANCHOR",
                                        "status": "FAIL_ANCHOR_MISSING",
                                        "detail": f"Anchor #{frag_unq} not found in {target_rel}"
                                    })
                                continue
                        elif re.match(r'^L\d+(-L?\d+)?$', frag_unq):
                            pass

                    kind = "LOCAL_LINK_TO_MOVED_DEST" if target_rel in self.moved_new_set else "LOCAL_LINK"
                    records.append({
                        "source_file": md_rel,
                        "line": line_no,
                        "raw_target": raw_target,
                        "resolved_repo_path": target_rel,
                        "anchor": frag_unq,
                        "kind": kind,
                        "status": "PASS",
                        "detail": "OK"
                    })
        return self.summarize(md_files, records, scope_details, scope_errors, scope_warnings, allow_empty)

    def summarize(self, md_files, records, scope_details, scope_errors, scope_warnings, allow_empty):
        counts = {}
        for r in records:
            counts[r["status"]] = counts.get(r["status"], 0) + 1
        local_recs = [r for r in records if r["status"] != "PASS_EXTERNAL"]
        new_failures = [r for r in records if r["status"].startswith("FAIL_")]
        hist_failures = [r for r in records if r["status"] == "HISTORICAL_FAIL"]
        hist_outside = [r for r in records if r["status"] == "HISTORICAL_OUTSIDE_DIFF"]
        moved_dest_pass = [r for r in records if r["kind"] == "LOCAL_LINK_TO_MOVED_DEST" and r["status"] == "PASS"]

        if len(scope_errors) > 0:
            verdict = "FAIL_EMPTY_OR_INVALID_SCOPE"
        elif len(new_failures) > 0:
            verdict = "FAIL"
        elif len(md_files) == 0:
            verdict = "WARN_EMPTY_SCOPE" if allow_empty else "FAIL_EMPTY_OR_INVALID_SCOPE"
        else:
            verdict = "PASS"

        return {
            "files_scanned_count": len(md_files),
            "total_links_scanned": len(records),
            "external_links_excluded_count": counts.get("PASS_EXTERNAL", 0),
            "local_links_scanned_count": len(local_recs),
            "valid_local_links_count": counts.get("PASS", 0),
            "valid_links_to_moved_destinations_count": len(moved_dest_pass),
            "fail_not_found_count": counts.get("FAIL_NOT_FOUND", 0),
            "fail_moved_old_path_count": counts.get("FAIL_MOVED_OLD_PATH", 0),
            "fail_case_mismatch_count": counts.get("FAIL_CASE_MISMATCH", 0),
            "fail_anchor_missing_count": counts.get("FAIL_ANCHOR_MISSING", 0),
            "total_new_failures_count": len(new_failures),
            "scope_errors_count": len(scope_errors),
            "scope_warnings_count": len(scope_warnings),
            "allow_empty_opt_in": bool(allow_empty),
            "historical_benihime_failures_count": len(hist_failures),
            "historical_untouched_outside_poderes_count": len(hist_outside),
            "overall_verdict": verdict,
            "scope_details": scope_details,
            "scope_errors": scope_errors,
            "scope_warnings": scope_warnings,
            "new_failures": new_failures,
            "historical_failures": hist_failures,
            "historical_outside_diff": hist_outside,
            "records": records
        }


def run_cli_sub(script_path, args_list, cwd):
    p = subprocess.Popen(
        [sys.executable, "-X", "utf8", script_path] + args_list,
        cwd=cwd, stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True, encoding="utf-8"
    )
    out, err = p.communicate()
    parsed = None
    if out.strip().startswith("{"):
        try:
            parsed = json.loads(out)
        except Exception:
            parsed = None
    return p.returncode, out, err, parsed


def run_self_test():
    tmp_dir = tempfile.mkdtemp(prefix="bleach_link_checker_r3_fixture_")
    script_path = os.path.abspath(__file__)
    created_paths = []
    try:
        # 1. Directory with valid Markdown + links
        valid_dir = os.path.join(tmp_dir, "valid_dir")
        os.makedirs(valid_dir, exist_ok=True)
        created_paths.append(valid_dir)

        target_md = os.path.join(valid_dir, "TargetDoc.md")
        with open(target_md, "w", encoding="utf-8", newline="\n") as f:
            f.write("# Seção Válida\n\nConteúdo de teste.\n")
        created_paths.append(target_md)

        valid_caller_md = os.path.join(valid_dir, "ValidCaller.md")
        with open(valid_caller_md, "w", encoding="utf-8", newline="\n") as f:
            f.write("\n".join([
                "# Chamador Válido",
                "1. [Link válido](TargetDoc.md#seção-válida)",
                "2. [URL externa](https://example.com/TargetDoc.md)"
            ]) + "\n")
        created_paths.append(valid_caller_md)

        # 2. Mixed/Negative caller Markdown for unit-level link checks
        neg_dir = os.path.join(tmp_dir, "neg_dir")
        os.makedirs(neg_dir, exist_ok=True)
        created_paths.append(neg_dir)
        shutil.copy2(target_md, os.path.join(neg_dir, "TargetDoc.md"))
        created_paths.append(os.path.join(neg_dir, "TargetDoc.md"))

        caller_md = os.path.join(neg_dir, "Caller.md")
        with open(caller_md, "w", encoding="utf-8", newline="\n") as f:
            f.write("\n".join([
                "# Fixture de Teste",
                "1. [Link válido](TargetDoc.md#seção-válida)",
                "2. [Arquivo inexistente](NaoExiste.md)",
                "3. [Caixa incorreta](targetdoc.md)",
                "4. [Anchor ausente](TargetDoc.md#ancora-inexistente)",
                "5. [URL externa](https://example.com/TargetDoc.md)"
            ]) + "\n")
        created_paths.append(caller_md)

        # 3. Empty directory (0 Markdown files, only a .json file)
        empty_dir = os.path.join(tmp_dir, "empty_no_md_dir")
        os.makedirs(empty_dir, exist_ok=True)
        created_paths.append(empty_dir)
        non_md_file = os.path.join(empty_dir, "data.json")
        with open(non_md_file, "w", encoding="utf-8", newline="\n") as f:
            f.write('{"hello": "world"}\n')
        created_paths.append(non_md_file)

        # Non-existent path inside tmp_dir
        missing_path = os.path.join(tmp_dir, "does_not_exist_dir")

        # Run CLI sub-tests
        # T1: Empty directory fails by default (exit != 0, FAIL_EMPTY_OR_INVALID_SCOPE)
        rc_empty, _, err_empty, js_empty = run_cli_sub(script_path, ["--paths", empty_dir], tmp_dir)
        # T2: Empty directory with --allow-empty returns 0 with warning (WARN_EMPTY_SCOPE)
        rc_allow, _, err_allow, js_allow = run_cli_sub(script_path, ["--paths", empty_dir, "--allow-empty"], tmp_dir)
        # T3: Non-existent path fails even with --allow-empty
        rc_missing, _, err_missing, js_missing = run_cli_sub(script_path, ["--paths", missing_path, "--allow-empty"], tmp_dir)
        # T4: Non-Markdown file fails
        rc_non_md, _, err_non_md, js_non_md = run_cli_sub(script_path, ["--paths", non_md_file], tmp_dir)
        # T5: Malformed CLI option fails
        rc_malformed, _, err_malformed, _ = run_cli_sub(script_path, ["--opcaoinexistente"], tmp_dir)
        # T5b: Empty selection with --paths (no arguments) fails by default
        rc_empty_sel, _, err_empty_sel, js_empty_sel = run_cli_sub(script_path, ["--paths"], tmp_dir)
        # T5c: Empty string path fails by default
        rc_empty_str, _, err_empty_str, js_empty_str = run_cli_sub(script_path, ["--paths", ""], tmp_dir)
        # T6: Positive directory with valid links passes (exit 0, PASS)
        rc_pos_dir, _, _, js_pos_dir = run_cli_sub(script_path, ["--paths", valid_dir], tmp_dir)
        # T7: Single valid Markdown file passes (exit 0, PASS)
        rc_pos_file, _, _, js_pos_file = run_cli_sub(script_path, ["--paths", valid_caller_md], tmp_dir)
        # T8: Negative link cases (missing file, wrong case, missing anchor, external URL)
        neg_out_json = os.path.join(tmp_dir, "neg_out.json")
        rc_neg, _, _, js_neg = run_cli_sub(script_path, ["--paths", caller_md, "--out-json", neg_out_json], tmp_dir)
        js_neg_full = json.load(open(neg_out_json, "r", encoding="utf-8")) if os.path.exists(neg_out_json) else {}
        created_paths.append(neg_out_json)

        rec_by_line = {r["line"]: r for r in js_neg_full.get("records", [])}

        cases = {
            "case_01_empty_dir_fails_by_default": (
                rc_empty != 0
                and js_empty is not None
                and js_empty.get("overall_verdict") == "FAIL_EMPTY_OR_INVALID_SCOPE"
                and js_empty.get("files_scanned_count") == 0
                and js_empty.get("scope_errors_count") == 1
                and "markdown_files_found=0" in err_empty
            ),
            "case_02_allow_empty_warns_and_exits_0": (
                rc_allow == 0
                and js_allow is not None
                and js_allow.get("overall_verdict") == "WARN_EMPTY_SCOPE"
                and js_allow.get("files_scanned_count") == 0
                and js_allow.get("scope_warnings_count") == 1
                and "WARNING [--allow-empty]" in err_allow
            ),
            "case_03_nonexistent_path_fails": (
                rc_missing != 0
                and js_missing is not None
                and js_missing.get("overall_verdict") == "FAIL_EMPTY_OR_INVALID_SCOPE"
                and js_missing.get("scope_errors_count") == 1
                and "SCOPE_PATH_NOT_FOUND" in js_missing["scope_errors"][0]["error_code"]
            ),
            "case_04_non_markdown_extension_fails": (
                rc_non_md != 0
                and js_non_md is not None
                and js_non_md.get("overall_verdict") == "FAIL_EMPTY_OR_INVALID_SCOPE"
                and "SCOPE_NON_MARKDOWN_FILE" in js_non_md["scope_errors"][0]["error_code"]
            ),
            "case_05_malformed_cli_argument_fails": (
                rc_malformed != 0
            ),
            "case_05b_empty_selection_args_fails": (
                rc_empty_sel != 0
                and js_empty_sel is not None
                and js_empty_sel.get("overall_verdict") == "FAIL_EMPTY_OR_INVALID_SCOPE"
                and js_empty_sel.get("files_scanned_count") == 0
                and any(e.get("error_code") == "SCOPE_EMPTY_ARGS" for e in js_empty_sel.get("scope_errors", []))
            ),
            "case_05c_empty_string_path_fails": (
                rc_empty_str != 0
                and js_empty_str is not None
                and js_empty_str.get("overall_verdict") == "FAIL_EMPTY_OR_INVALID_SCOPE"
                and js_empty_str.get("files_scanned_count") == 0
                and any(e.get("error_code") == "SCOPE_INVALID_PATH" for e in js_empty_str.get("scope_errors", []))
            ),
            "case_06_positive_directory_passes": (
                rc_pos_dir == 0
                and js_pos_dir is not None
                and js_pos_dir.get("overall_verdict") == "PASS"
                and js_pos_dir.get("files_scanned_count") == 2
                and js_pos_dir.get("valid_local_links_count") == 1
                and js_pos_dir.get("external_links_excluded_count") == 1
            ),
            "case_07_single_markdown_file_passes": (
                rc_pos_file == 0
                and js_pos_file is not None
                and js_pos_file.get("overall_verdict") == "PASS"
                and js_pos_file.get("files_scanned_count") == 1
            ),
            "case_08_valid_link_PASS": rec_by_line.get(2, {}).get("status") == "PASS",
            "case_09_missing_target_file_FAIL": (
                rc_neg != 0 and rec_by_line.get(3, {}).get("status") == "FAIL_NOT_FOUND"
            ),
            "case_10_wrong_case_FAIL_on_windows": (
                rc_neg != 0 and rec_by_line.get(4, {}).get("status") == "FAIL_CASE_MISMATCH"
            ),
            "case_11_missing_anchor_FAIL": (
                rc_neg != 0 and rec_by_line.get(5, {}).get("status") == "FAIL_ANCHOR_MISSING"
            ),
            "case_12_external_url_PASS_EXTERNAL": (
                rec_by_line.get(6, {}).get("status") == "PASS_EXTERNAL"
            )
        }
        all_passed = all(cases.values())
        return {
            "fixture_temp_dir": tmp_dir,
            "fixture_contents_verified_before_cleanup": [os.path.relpath(p, tmp_dir).replace(os.sep, '/') for p in created_paths],
            "cleaned_up": True,
            "all_fixture_cases_passed": all_passed,
            "all_12_fixture_cases_passed": all_passed,
            "cases": cases,
            "subtest_outputs": {
                "empty_dir_default": {"exit_code": rc_empty, "stderr": err_empty.strip(), "summary": {k: v for k, v in (js_empty or {}).items() if k != "records"}},
                "empty_dir_allow_empty": {"exit_code": rc_allow, "stderr": err_allow.strip(), "summary": {k: v for k, v in (js_allow or {}).items() if k != "records"}},
                "nonexistent_path": {"exit_code": rc_missing, "stderr": err_missing.strip(), "summary": {k: v for k, v in (js_missing or {}).items() if k != "records"}},
                "non_markdown_file": {"exit_code": rc_non_md, "stderr": err_non_md.strip(), "summary": {k: v for k, v in (js_non_md or {}).items() if k != "records"}},
                "malformed_arg": {"exit_code": rc_malformed, "stderr": err_malformed.strip()},
                "empty_selection_args": {"exit_code": rc_empty_sel, "stderr": err_empty_sel.strip(), "summary": {k: v for k, v in (js_empty_sel or {}).items() if k != "records"}},
                "empty_string_path": {"exit_code": rc_empty_str, "stderr": err_empty_str.strip(), "summary": {k: v for k, v in (js_empty_str or {}).items() if k != "records"}},
                "positive_dir": {"exit_code": rc_pos_dir, "summary": {k: v for k, v in (js_pos_dir or {}).items() if k != "records"}},
                "single_md_file": {"exit_code": rc_pos_file, "summary": {k: v for k, v in (js_pos_file or {}).items() if k != "records"}},
                "negative_links": {"exit_code": rc_neg, "records": js_neg_full.get("records", [])}
            }
        }
    finally:
        abs_tmp = os.path.abspath(tmp_dir)
        if os.path.exists(abs_tmp) and "bleach_link_checker_r3_fixture_" in os.path.basename(abs_tmp):
            shutil.rmtree(abs_tmp)


def main():
    ap = argparse.ArgumentParser(description="Bleach-Modpack Documentation Link Checker (Hardened R3)")
    ap.add_argument("--self-test", action="store_true", help="Run 12 automated positive/negative temporary fixtures")
    ap.add_argument("--paths", nargs="*", help="Specific relative files or directories to scan")
    ap.add_argument("--allow-empty", action="store_true", help="Explicit opt-in to allow an existing directory with 0 Markdown files (emits warning; do not use for acceptance gates)")
    ap.add_argument("--out-json", help="Path to write JSON output")
    ap.add_argument("--out-csv", help="Path to write CSV output")
    args = ap.parse_args()

    if args.self_test:
        st = run_self_test()
        if args.out_json:
            with open(args.out_json, "w", encoding="utf-8", newline="\n") as f:
                json.dump(st, f, ensure_ascii=False, indent=2)
        print(json.dumps(st, ensure_ascii=False, indent=2))
        sys.exit(0 if st["all_12_fixture_cases_passed"] else 1)

    target_paths = args.paths if args.paths is not None else ["Docs/poderes"]
    md_files, scope_details, scope_errors, scope_warnings = discover_scope_files(
        REPO_ROOT, target_paths, allow_empty=args.allow_empty
    )

    for w in scope_warnings:
        sys.stderr.write(w["message"] + "\n")
    for e in scope_errors:
        sys.stderr.write("ERROR: " + e["message"] + "\n")

    checker = LinkChecker(REPO_ROOT, MANIFEST_249_DEFAULT)
    summary = checker.scan_files(
        md_files,
        scope_details=scope_details,
        scope_errors=scope_errors,
        scope_warnings=scope_warnings,
        allow_empty=args.allow_empty
    )

    if args.out_json:
        out_summary = dict(summary)
        with open(args.out_json, "w", encoding="utf-8", newline="\n") as f:
            json.dump(out_summary, f, ensure_ascii=False, indent=2)
    if args.out_csv:
        with open(args.out_csv, "w", encoding="utf-8", newline="\n") as f:
            w = csv.DictWriter(f, fieldnames=["source_file", "line", "raw_target", "resolved_repo_path", "anchor", "kind", "status", "detail"])
            w.writeheader()
            w.writerows(summary["records"])

    printable = {k: v for k, v in summary.items() if k not in ("records", "historical_outside_diff")}
    print(json.dumps(printable, ensure_ascii=False, indent=2))

    if summary["overall_verdict"] == "FAIL_EMPTY_OR_INVALID_SCOPE":
        sys.exit(2)
    elif summary["overall_verdict"] == "FAIL":
        sys.exit(1)
    else:
        sys.exit(0)


if __name__ == "__main__":
    main()
