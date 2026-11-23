# Licenciamento, Terceiros e Auditoria Autoral — Guia Canônico Vigente

> **Frente Antigravity C — Documento Canônico: Licenças, Terceiros e Direitos**  
> **Status:** `vigente` | **Data:** 09/11/2026 | **Localização Obrigatória:** `Docs/poderes/licencas/`  
> **Fontes Primárias Integradas:** [continuidade-quincy-senbon-xerj-2026-10-31.md](../continuidade-quincy-senbon-xerj-2026-10-31.md), [69-voz-benihime-mei.md](69-voz-benihime-mei.md), [71-audios-fornecidos-benihime.md](71-audios-fornecidos-benihime.md), [audios-fontes-versionadas-2026-10-26.md](../historico/orquestracao/audios-fontes-versionadas-2026-10-26.md).

---

## 1. Regime de Licenciamento do Código e Repositório

O Bleach Modpack é um projeto derivado de código aberto cuja base histórica tem raízes no projeto *Dragon Mine Z*:

- **Licença Geral de Código:** **GNU General Public License v3.0 (GPL-3.0)**.
- **Termos Aplicáveis:** Qualquer redistribuição ou trabalho derivado deve preservar avisos de copyright, manter o código-fonte correspondente disponível e ser publicado sob os mesmos termos da GPL-3.0.
- **Relação com Direitos Proprietários:** A licença GPL-3.0 abrange estritamente o código-fonte desenvolvido. Ela **não** concede direitos sobre as propriedades intelectuais registradas de *Bleach* (Tite Kubo / Shueisha / TV Tokyo) ou *Minecraft* (Mojang / Microsoft). O modpack é destinado exclusivamente ao uso pessoal, recreativo e comunitário sem fins lucrativos.

---

## 2. Dossiê de Contato: Ivan / XERJ Corpus Hub

Em 31 de outubro de 2026, foi registrado contato originado do projeto XERJ (`founders@xerj.org`), demonstrando interesse na indexação de trechos do commit `1791be5d4fcb6d218b821f229953ad67cda0d7bb` (Hyorinmaru, áudio e câmera) no Corpus Hub do projeto:

### 2.1 Postura Jurídica e Factual do Projeto (Cláusulas Estritas)

1. **Preferência Firme por GPL-3.0:** O projeto mantém preferência inequívoca pela manutenção da licença GPL-3.0 para todas as suas contribuições e recortes.
2. **Nenhuma Autorização MIT Concedida:** Não foi concedida autorização para relicenciamento ou inclusão sob licença MIT, permissiva ou proprietária.
3. **Escopo e Atribuição em Aberto:** O escopo exato das linhas sugeridas para indexação e os termos formais de atribuição permanecem indefinidos e pendentes de esclarecimento.
4. **Envio de Mensagem Sem Confirmação:** O histórico de registros do projeto confirma que foi redigido um rascunho de resposta pelo usuário; contudo, **o envio desse e-mail NÃO foi confirmado e nenhuma resposta subsequente foi recebida**. Nenhuma ferramenta ou colaborador autônomo (Codex ou Antigravity) tem autorização para emitir comunicações externas ou conceder licenças em nome da equipe.
5. **Localização Canônica:** A documentação e o histórico referente a este tópico permanecem preservados em `Docs/poderes` ([continuidade-quincy-senbon-xerj-2026-10-31.md](../continuidade-quincy-senbon-xerj-2026-10-31.md)).

---

## 3. Fontes de Áudio, Vozes e Stems

### 3.1 Benihime (Ciclos 69 e 71)

- **Vozes Sintéticas Iniciais (Ciclo 69):** Síntese via motor HTS Voice Mei para prototipagem rápida de falas (`69-voz-benihime-mei.md`).
- **Vozes e Masters Fornecidos pelo Usuário (Ciclo 71):** Três faixas master WAV PCM (`Bankai_voice_clean.wav`, `Kannonbiraki_Benihime_Aratame_voice_clean.wav`, `bankai_final_ordered_30s.wav`) fornecidas pelo usuário e versionadas em `tools/audio/source` (`71-audios-fornecidos-benihime.md`).
- *Escopo de Uso:* Uso pessoal local. Não possuem licença Creative Commons atribuída e são convertidas deterministicamente para OGG Vorbis via `tools/audio/import_benihime_user_audio.py`.

### 3.2 Ryūjin Jakka (Ciclos v14e, v15 e v16)

- **Vozes:** Gravações orais executadas e fornecidas pelo usuário do projeto para as invocações "Bankai" e "Zanka no Tachi".
- **Efeitos e Stems Musicais:** Gerados proceduralmente com suporte de ferramentas de áudio assistidas (Manus), sem amostragem de áudios comerciais do anime.
- *Escopo de Uso:* Uso estritamente pessoal e local integrado ao modpack em desenvolvimento.

---

## 4. Rastreabilidade e Histórico de Revisões

| Arquivo Fonte | Data | Decisão Extraída / Papel | Status |
|---|---|---|---|
| [`continuidade-quincy-senbon-xerj-2026-10-31.md`](../continuidade-quincy-senbon-xerj-2026-10-31.md) | 31/10/2026 | Registro de contato XERJ, preferência GPL e e-mail não confirmado | `vigente` (incorporado) |
| [`69-voz-benihime-mei.md`](69-voz-benihime-mei.md) | 19/10/2026 | Licença e metadados da voz sintética HTS Mei | `histórico útil` |
| [`71-audios-fornecidos-benihime.md`](71-audios-fornecidos-benihime.md) | 20/10/2026 | Protocolo de importação dos masters WAV da Benihime | `vigente` (incorporado) |
| [`audios-fontes-versionadas-2026-10-26.md`](../historico/orquestracao/audios-fontes-versionadas-2026-10-26.md) | 26/10/2026 | Versionamento das fontes WAV em tools/audio/source | `vigente` (incorporado) |
