# 01 — RELATORIO-SINCRONIZACAO-G1.md
## Relatório de Sincronização Segura da Skill Local (`bleach-graphics-engineer`)

**Data:** 16/11/2026  
**Atividade:** G1.0 — Sincronização segura da skill local antes do início dos estudos técnicos da G1  
**Diretório Alvo:** `C:\Users\joaop\Documents\Skills para IA\01-Repositorios-GitHub\05-modelagem-nicho\bleach-graphics-engineer`  
**Fontes Canônicas (Notion — Somente Leitura):**
- Dossiê Técnico: `https://app.notion.com/p/41973e568a1c8132b7fcdbeb29da3587`
- Skill Canônica: `https://app.notion.com/p/41973e568a1c810fadcdd228e64a6ae9`

---

## 1. Verificação Prévia e Backups Criados

Antes de qualquer edição, os dois arquivos autorizados foram lidos integralmente e copiados para backups identificáveis tanto na própria pasta da skill quanto no laboratório isolado da Frente G (`render-lab/g1/backups/`):

| Arquivo | Caminho | SHA-256 Verificado |
|---|---|---|
| `SKILL.md` (Original / Backup) | `...\bleach-graphics-engineer\SKILL.md.bak-20261116`<br>`...\antigravity-graphics-lab\render-lab\g1\backups\SKILL.md.bak-20261116` | `34B624BF44F703FBD35E20C9F2AF6504CE91A1844CF5BC733A1098D0B75A4086` |
| `PROMPT-ANTIGRAVITY.md` (Original / Backup) | `...\bleach-graphics-engineer\PROMPT-ANTIGRAVITY.md.bak-20261116`<br>`...\antigravity-graphics-lab\render-lab\g1\backups\PROMPT-ANTIGRAVITY.md.bak-20261116` | `D25C3EE631F9DA1AB2AA290E82D3525357EAB5EEC613D686F38A512AACDFE5E9` |
| `SKILL.md` (Atualizado em G1.0) | `...\bleach-graphics-engineer\SKILL.md` | `A8E781B1CF9DEFEB60780787295742671306B5E5DA17DCB449B249A7D77158EA` |
| `PROMPT-ANTIGRAVITY.md` (Atualizado em G1.0) | `...\bleach-graphics-engineer\PROMPT-ANTIGRAVITY.md` | `05FDD19A0B35A41CC4B47B4D5955A2960276A7ECBB7541C3CB01BFE4B4BD55C4` |

Os arquivos `references/benchmark-template.md` e `references/playlist-estudo.md` foram inspecionados e mantidos intactos (compatíveis com o fluxo G0–G8). Nenhuma outra skill ou pasta do acervo foi alterada.

---

## 2. Resumo das Correções Aplicadas

1. **Identidade de Projeto Independente:** Formalizado o **Bleach Graphics Pack / Bleach Shader Lab** como projeto independente com 6 módulos desacoplados (`bleach-shaderpack`, `bleach-graphics-client`, `bleach-vfx-assets`, `bleach-graphics-bridge`, `Bleach Graphics Manager`, `render-lab`) e integração opcional com o Bleach Mod.
2. **Substituição de G0–G7 por G0–G8 Sequencial:** Removida a numeração antiga G0–G7 e a permissão histórica que autorizava executar G0–G3 simultaneamente.
3. **Estado Oficial das Fases (16/11/2026):**
   - **G0:** Oficialmente aprovada.
   - **G1:** Única fase atualmente autorizada.
   - **G2–G8:** Não autorizadas; avanço automático entre fases estritamente proibido.
4. **Regra do Notion:** Explicitado que o Notion é estritamente somente leitura para o Antigravity.
5. **Regras de Evidência e Segurança:** Exigência de relatório por gate, classificação explícita de validação (`PROJETADO`, `VALIDADO ESTATICAMENTE`, `EXECUTADO`, `BLOQUEADO`), proibição de `git pull` automático de branches de poderes e preservação do trabalho de outros agentes.

---

## 3. Diffs Registrados

Os diffs completos gerados via `git diff --no-index` estão arquivados em:
- [SKILL.md.diff](backups/SKILL.md.diff)
- [PROMPT-ANTIGRAVITY.md.diff](backups/PROMPT-ANTIGRAVITY.md.diff)

### Trecho Essencial do Diff (`PROMPT-ANTIGRAVITY.md`)
```diff
-# Primeira tarefa para o Antigravity — Frente G
-
-Ative a skill `/bleach-graphics-engineer` no checkout do Bleach-Modpack. Primeiro confirme qual branch e diretório estão abertos; o GEMINI.md existente trata de uma frente antiga de design, que não deve ser sobrescrita. Faça somente G0–G3: auditoria dos renderizadores/dependências e das opções gráficas, estudo verificável da playlist fornecida, matriz de compatibilidade dos mods e plano de benchmarks, além da proposta de Bleach Graphics Manager. **Não instale ferramentas nem altere código de produção neste ciclo.** Relate as informações e evidências coletadas, lacunas e a recomendação do primeiro protótipo gráfico a ser aprovado.
+# Tarefa Operacional — Antigravity | Frente G (Bleach Graphics Pack)
+
+1. Consulte em modo **estritamente somente leitura** o dossiê técnico canônico (`https://app.notion.com/p/41973e568a1c8132b7fcdbeb29da3587`) e a skill vigente (`https://app.notion.com/p/41973e568a1c810fadcdd228e64a6ae9`) no Notion. Nunca crie, edite, mova ou exclua páginas no Notion.
+2. Trabalhe exclusivamente na worktree isolada `C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab` (branch `antigravity/graphics-lab`, base `662239f1e08cdc7f838b32941daaa7f9d2b6687e`), preservando intactos o checkout principal do Bleach Mod e as worktrees de outros agentes. Não faça `git pull` automático, commit, push, merge, rebase, reset ou stash sem autorização explícita.
+3. Respeite a sequência obrigatória de fases **G0–G8**, executando **apenas a fase expressamente autorizada pelo usuário**:
+   - **G0:** Oficialmente aprovada em 16/11/2026.
+   - **G1:** Fase atualmente autorizada (sincronização segura desta skill local com backup/diff, currículo OpenGL/GLSL, catalogação verificável da playlist do usuário, exercícios práticos E01–E07 em `render-lab/g1/`, matriz de eficiência e autoavaliação).
+   - **G2–G8:** Não autorizadas até aprovação humana específica de cada gate anterior.
+4. O **Bleach Graphics Pack** é um projeto gráfico independente (`bleach-shaderpack`, `bleach-graphics-client`, `bleach-vfx-assets`, `bleach-graphics-bridge`, `Bleach Graphics Manager`, `render-lab`) com integração opcional ao Bleach Mod e foco em hardware modesto (Intel Iris Xe / 16 GB RAM).
+5. Não instale ferramentas por iniciativa própria, não altere código de produção do Bleach Mod e não avance para a fase seguinte sem revisão técnica central e aprovação explícita do usuário. Ao concluir a fase autorizada, entregue os relatórios locais e pare com `GATE Gx — AGUARDANDO REVISÃO CENTRAL E APROVAÇÃO DO USUÁRIO.`.
```

---

## 4. Verificação Pós-Edição

- Frontmatter YAML de `SKILL.md` validado (`name: bleach-graphics-engineer`, `description` entre aspas duplas).
- Ambos os arquivos proíbem explicitamente saltar gates ou escrever no Notion.
- Backups íntegros com hashes SHA-256 idênticos aos originais.
- Relacionado a: [RELATORIO-FINAL-G1.md](RELATORIO-FINAL-G1.md) · [CADERNO-GLSL-G1.md](CADERNO-GLSL-G1.md).
