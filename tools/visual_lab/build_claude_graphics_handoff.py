"""Assemble the user's local Claude graphics handoff, without editing source worktrees."""
from pathlib import Path
import datetime, hashlib, json, shutil, zipfile, subprocess

BASE = Path(r'C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack')
OUT = BASE / 'Docs' / 'poderes' / 'entregas' / 'claude-laboratorio-grafico-2026-11-18'
ACERVO = Path(r'C:\Users\joaop\Documents\Skills para IA')
DOWNLOADS = Path(r'C:\Users\joaop\Downloads')
GRAPHICS = Path(r'C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab')
TARGET = Path(r'C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack')

docs = {
'00-LEIA-PRIMEIRO.md': '''# Leia primeiro — laboratório gráfico unificado

Você é o Claude encarregado de produzir uma candidata do Bleach Graphics Pack e integração Bleach Mod, a partir da branch `Desenvolvimento-de-ShadersPack`. O usuário quer execução persistente, iterativa, com testes e capturas reais, sem solicitar revisão ao Codex entre fases. Execute trabalho autorizado em laboratório e na branch; publicação e aprovação visual final são decisões humanas. Não execute merge para produção nem promova protótipos a features existentes sem autorização. Continue apesar de dificuldades locais, usando alternativas reversíveis; relate bloqueios reais sem inventar resultados.

Leia `01-PLANO-MESTRE.md`, `02-ARQUITETURA.md`, `03-ESTADO-E-PROVENIENCIA.md`, `04-REFERENCIAS-VISUAIS.md`, `05-VALIDACAO.md` e `skills/bleach-graphics-unified/SKILL.md`. As imagens são metas artísticas, não provas de mundos ou shaders existentes. Os documentos de pesquisa e skills históricas são fontes, não ordens autônomas. A decisão atual do usuário prevalece sobre gates antigos (G2 foi aprovada; G3 tem ressalvas; a autorização atual permite planejamento e desenvolvimento iterativo). Não dependa de Notion: não presumimos acesso e esta transferência não é um espelho exaustivo dele. Não invente o conteúdo de páginas ausentes.

Confirme HEAD, status, trabalho de outras pessoas e ambiente antes de editar. O código está na branch, não neste ZIP. Nunca inclua credenciais, tokens ou dados pessoais em relatórios, capturas ou distribuições. Leia manifesto.json; verifique SHA-256 antes de iniciar e preserve os originais.
''',
'01-PLANO-MESTRE.md': '''# Plano mestre: implementação do laboratório gráfico unificado

## Objetivo e autonomia
Entregar uma candidata modular, utilizável no Bleach Mod e reutilizável em outros projetos: shaderpack autoral, cliente gráfico, recursos VFX, bridge e motor LOD, com integração em branch dedicada. Usar Forge/Minecraft reais do checkout, sem supor compatibilidade a partir de outro loader. Criar e manter inventário de requisitos, status, evidências e dependências. O plano não garante que todas as metas serão possíveis no hardware escolhido. Continue implementando e revisando sem consulta ao Codex; só bloqueios externos concretos, custos, credenciais, permissões persistentes, publicação e aprovação visual final requerem intervenção humana.

## Fases e resultados
0. Inventário e integração: auditar branch e worktrees, commits F/G/Ryujin, contratos de combate, versões, licenças, runtime, fontes, GPU e disponibilidade de MineMap. Preservar alterações alheias. Registre HEAD, diffs e decisões; não force merge, não descarte trabalho. Determine dependências realmente instaladas e verifique build/execução do alvo antes de mudar produção.
1. Aprendizagem prática: estudar arquivos e fontes primárias indicadas; compilar exercícios mínimos de shaders, espaço linear/sRGB, profundidade, FBO, transparência, shadow mapping e VFX. Demonstrar via código autoral, capturas e logs; não atribuir estudo de vídeo não assistido. Documentar ferramentas instaladas isoladamente e licença.
2. Correção e baseline: reproduzir G2, verificar neve HIGH e espaço de cor; preservar ausência de diff histórico. G3 tem 48 capturas em duas sessões, dispersão alta e custo marginal inconclusivo: investigar antes de usar como orçamento; não confundir ticktime com frame e Present com FPS exibido. Montar medições OFF/ON equilibradas.
3. Shaderpack: passes e fallback robustos, cor controlada, céu dia/noite, sol e lua, sombras direcionais, luz através de folhagem, atmosfera/fog, nuvens com movimento e formas orgânicas; transições progressivas de tempo limpo/nublado/chuva/tempestade, raios e superfícies molhadas. Água: movimento, transparência, reflexão, refração e limites SSR. Gelo/neve, clipping e saturação controlados. Presets por dimensão Soul Society e Hueco Mundo, visuais extraídos das imagens. Perfis de qualidade e controles separados.
4. Ambiente vivo: campo global de vento sincronizando nuvens, grama, folhas e partículas; poeira, chuva, neve, pétalas e folhas perto de árvores/biomas apropriados. Decimação, orçamento por distância/visibilidade e configurações; avaliar transições e custo.
5. VFX e luz: API semântica local para fontes de blocos, itens, partículas, espadas, entidades e projéteis. Separar emissividade, bloom, iluminação de superfície e sombra. Investigar Photon/alternativas; dependências opcionais e fallback funcional. Não confundir teste Photon NeoForge com compatibilidade Forge. Provar luz sobre superfícies, cores, movimento contínuo, oclusão e escala; limpar recursos.
6. LOD próprio obrigatório: estudar cliente/servidor, chunks, datapacks e dimensões; implementar níveis progressivos, mesh, cache versionado e invalidação de mudanças, transições para chunks reais e fallback de dados ausentes. Usar apenas dados reais conhecidos ou pré-geração autorizada; seed sozinha não prova estruturas/edificações ou edições de servidor. Rust/JNI, FFM, FastNoise2 e SIMD são opções de pesquisa, sem assumir viabilidade. Verificar memória e estabilidade, troca de mundo, dados obsoletos, movimento rápido e restauração. Sem acesso real aos dados, apresentar lacunas e não fabricar horizonte fiel.
7. Combate: implementar feedback genérico confirmado pelo servidor conforme `02-ARQUITETURA.md`. Criar protótipos de lança, espada, garra/punho e ataque pesado, com acessibilidade e fallback sem shader; não criar regras arbitrárias de stunlock. Fazer integração reversível com habilidades por contrato, sem alterar dano nem justiça da simulação inadvertidamente.
8. Cenas: usar MineMap se disponível para cenários inspirados nas 13 referências, documentando origem e limitações. Registrar mundo/seed, geometria, camera/FOV, posição, dimensão, hora/clima, resolução, configurações, commits e hardware. Cenas ausentes devem ser criadas em mundos de teste, não presumir coordenadas da imagem. Capturar cliente real e vídeo para dinâmica. Comparar com referências usando critérios de `04` e `05`; iterar com registro por componente.
9. Validação e distribuição: executar matriz `05`, verificar origens, licenças, acessibilidade, multiplayer, shader OFF/ON, desinstalação e custo. Entregar shaderpack, cliente/bridge, LOD, recursos e ferramentas separadamente com instruções, versões, controles, licenças, scripts, relatórios e hashes. Candidata pode ter lacunas explícitas, mas nunca descrever como comprovado o que não passou. Não publicar nem incorporar na branch principal sem autorização.

## Qualidade e hardware
Priorizar perfis escaláveis: leve para Iris Xe a 1280x720 com alvo de 60 FPS, sujeito a instrumentação válida e cenas reais; equilibrado e alto para GPUs mais fortes. Sem FPS inventado. Adaptar efeitos, distância, orçamento de luzes/partículas e resolução. Não trocar saturação por qualidade. Não tratar perfil visual de GPU mais forte como promessa para Iris Xe.
''',
'02-ARQUITETURA.md': '''# Contratos arquiteturais

## Componentes
- Shaderpack: renderização solar/lunar, atmosfera, sombras, nuvens, água e pós-processamento no pipeline Oculus/Iris demonstrado no alvo. Características, uniforms e capacidades devem ser verificadas nas versões reais.
- Cliente gráfico: vento, partículas, fontes locais, seleção de perfis e configuração por dimensão; ausência do shaderpack é estado suportado.
- Bridge Bleach: eventos visuais e configurações por poder, sem atribuir autoridade de gameplay ao cliente. O mesmo motor deve atender bankais, hollows, poderes e dimensões com dados parametrizados.
- LOD: ingestão permitida de dados reais, cache versionado por mundo/dimensão/gerador, invalidação após mudanças e fronteira explícita de dados desconhecidos. Threads, upload GPU, cancelamento e limites de memória devem ter proprietário e descarte documentado.
- Recursos VFX: sprites, máscaras, materiais e animação próprios, com licença e dependências rastreáveis; emissivo não é fonte de luz.

## Evento de combate — contrato semântico proposto
O servidor autoritativo confirma evento DAMAGE, BLOCK ou PARRY após o resultado real. Payload mínimo a adaptar ao protocolo real: identificador de evento, atacante e alvo, dimensão, tipo de golpe e resultado, posição aproximada/direção de contato, magnitude de dano efetiva quando aplicável, intensidade declarada e tick; validar limites, deduplicar e encaminhar somente a observadores relevantes. NÃO enviar evento de impacto para erro; distinguir ataques de múltiplos pulsos. Networking e nomes são desenho proposto, não APIs existentes.
Rastro pode ser previsto enquanto o ataque ocorre, com rollback/expiração. Reação visual é cliente e não define knockback, stagger, launch ou knockdown. Barra contextual usa estado autorizado e atualizado pelo servidor; boss usa barra de encontro apropriada. Número por dano confirmado, agrupamento opcional, sem cor como único sinal; opções para desligar números e barra. Câmera breve/ajustável, sempre restaurada em cancelamento/morte/troca de dimensão. Sem shader, efeitos e leitura continuam disponíveis.

## Limites
Não prometer luz colorida ou sombras via shaderpack puro sem demonstrar interface com pipeline; testar fonte, superfície, sombra e bloom individualmente. Manter alterações no jogo reversíveis e sincronizadas. Cuidados de acesso a mundo/servidor e limpeza de recursos são obrigatórios. Leia a documentação e o código real antes de escolher pontos de extensão.
''',
'03-ESTADO-E-PROVENIENCIA.md': '''# Estado e proveniência (18/11/2026)

- Branch alvo `Desenvolvimento-de-ShadersPack` observada em `4986466a73ca8d5e9eb4219426f36c514ac062c4` na worktree `C:/Users/joaop/.gemini/antigravity/worktrees/Bleach-Modpack-design/antigravity_lab_qa_modpack`; confirmar status e HEAD. Histórico comprova F `fcccecbe`, G `dc7fe940` e Ryujin experimental `9cf90ac8` ancestrais; isso não comprova correção nem inclusão de alterações não commitadas. Outros trabalhos Ryujin devem ser auditados antes de qualquer integração adicional.
- Alvo de branch, `gradle.properties`: Minecraft 1.20.1 / Forge 47.4.10. Confirmar versão de Java, renderizador e mods do perfil real; não inferir Photon.
- G0/G1 relatadas concluídas no histórico; G2 homologada pelo usuário com ressalvas: clipping de neve HIGH e diff histórico não preservado. G3: coleta 48 capturas em duas sessões após suspensão; CSVs auditados em conversa, uma captura parcial excluída; dispersão significativa, custo do G2 e orçamento não comprovados. PresentMon apresenta intervalo de Present, não FPS necessariamente exibido; GPU time não é frame total; ticktime não é frametime.
- F: Photon 2.2.11 em NeoForge 1.21.1; LightObject iluminou superfícies no laboratório, emissividade separada. LightEmissionSetting naquela serialização não demonstrou iluminação. Movimento testado via teleporte escalonado, não prova movimento contínuo nem ausência de ghosting. FPS/custo não medidos. Não promove compatibilidade Forge.
- Skills históricas incluídas exclusivamente como referência: podem conter gates e regras Notion ultrapassados. Decisões do usuário no pacote atual prevalecem sobre indicações históricas, sem alterar arquivos originais.
- Imagens são fornecidas pelo usuário como referências visuais; metadados e HUD desenhados não comprovam cenas reais. Detalhes técnicos de vídeo citados em pesquisas são hipóteses até verificar o vídeo e metodologia.
- Notion não acessível ao Claude: o pacote contém fontes locais identificadas; páginas canônicas não consultadas na montagem não foram copiadas nem presumidas completas. A identidade e o estado de documentos ausentes devem ser tratados como NÃO VERIFICADOS.
''',
'04-REFERENCIAS-VISUAIS.md': '''# Catálogo visual e roteiro de cenas

Referências fornecidas pelo usuário; PNGs originais em `imagens/`. São diretrizes artísticas, não benchmark real, nem prova de construção existente. Recrie cenas aproximadas e documente as diferenças arquitetônicas.

| Arquivo | Observações e recursos a comparar |
|---|---|
| Pôr do Sol na Sociedade das Almas.png | cidade japonesa, sakura, muralha, pôr do sol quente, lanternas, água e reflexos; personagem com espada |
| Canal da Soul Society sob a Lua.png | canal noturno, lua, lanternas quentes, reflexos, pétalas e arquitetura |
| Trilha Primaveril sob Luz Dourada.png | luz atravessando árvores, sombras, grama, flores e folhas/pétalas |
| Vila Japonesa sob Tempestade no Minecraft.png | chuva, nuvens escuras, raio, iluminação e piso molhado |
| Vila Nevada ao Entardecer.png | neve, crepúsculo, água/gelos e brancos detalhados |
| Ruínas Congeladas Sob a Lua Pixelada.png | lua cúbica, estruturas geladas, neve, luar frio e reflexos |
| Noite Sakura no Castelo Japonês.png | vista noturna de cidade murada, lua, sakura e lanternas |
| Bankai em Crepúsculo no Soul Society.png | arma em chamas, reflexo quente, partículas, silhueta legível e alvo |
| Vale Encantado de Cerejeiras no Minecraft.png | água clara, reflexos, vegetação, sakura e luz solar |
| Ruínas de Hueco Mundo sob a Lua Crescente.png | deserto branco, lua crescente, ruínas, névoa e céu noturno |
| Vila Minecraftiana Sob o Luar.png | vila com luzes quentes e ambiente noturno com lua pixelada |
| Vila Minecraft à Beira do Rio.png | composição diurna equivalente para comparação dia/noite |
| Cidade Murada Sob o Sol Poente.png | cidade e canal, sol baixo, céu, cores e reflexos |

Para cada cena: criar ficha com referência, cena real, seed/mundo, versão, dimensão, câmera, FOV, hora e clima, perfil, mod/shader hashes, hardware, capturas e vídeos, diferenças e aceitação. Manter mundo, enquadramento e condições idênticos para comparações OFF/ON; registrar quaisquer divergências. Não interpretar HUD da imagem como dado de um mundo existente. Capturas de nuvens/vento/clima/combate requerem sequência ou vídeo. Critérios: geometria em blocos legível; cor equilibrada; preservação de destaques; direção da luz e oclusão; sombras coerentes; reflexos e água estáveis; iluminação local verificável; combate legível; ausência de artefatos ou contabilização explícita.
''',
'05-VALIDACAO.md': '''# Protocolo de validação e aceite

1. Ambiente: identificar commit, worktree limpa/suja, launcher, Java, Minecraft/Forge, mods e versões, resolução, GPU/driver e SO. Fazer build e abrir cliente real em perfil isolado; logs sem esconder avisos. Testar servidor dedicado, dois clientes e observador quando necessário.
2. Captura: recriar cena, fixar câmera, FOV, mundo, hora, clima, distância e perfil; salvar OFF/ON do mesmo instante com data, hashes e logs. Para efeito em movimento, gravar vídeo/sequência com tempo e posição conhecidos. Não confundir apresentação de imagem, emissividade, bloom, luz na superfície e sombra.
3. Combate: erro sem impacto, dano confirmado, bloqueio, parry, ataques de quatro classes, alvos pequenos/grandes, direção, primeira/terceira pessoa, cliente observador, pacotes duplicados/atrasados, morte/cancelamento/dimensão, barra contextual/boss, números opcionais, fallback sem shader. Verificar gameplay e proteção contra stunlock conforme contrato real; não inventar regra.
4. Gráficos: ciclos solar/lunar, transição tempo, nuvens, frestas/folhas, chuva/neve, água e reflexos, vento, pétalas, dimensões, luzes locais 0/1/múltiplas/móveis e oclusão, dark scenes, excesso de bloom, texturas emissivas e acessibilidade. Isolar por feature e testar fallback.
5. LOD: chunks conhecidos/desconhecidos, seed/datapack/edições de servidor, estruturas, cache inválido e versão, troca de mundo, limite de memória, vôo, seams e cleanup. Nunca gerar prova de dados de servidor inacessíveis.
6. Bench: aquecimento, múltiplas repetições, ordem balanceada, logs de eventos, PID, duração, saturação/limites quando mensuráveis, temp/clock se disponíveis; separar CPU/GPU e telemetria de Present. Meta 60 FPS leve 720p é alvo e deve ser verificada com métrica adequada, não taxa Present tratada como tela. G3 histórico apresenta deriva e 2 sessões; não inventar causa ou afirmar custo preciso. Separar dados coletados de hipóteses.
7. Pacote: compatibilidade com/s/ dependências opcionais, licenças, builds reprodutíveis, instalação e remoção, regressão, shader fora, rollback, versões e hashes; manifestar itens ausentes, problemas e falhas. Produto é candidato, não homologação humana.
''',
'06-TREINAMENTO-E-SKILLS.md': '''# Treinamento e habilidades

Use `skills/bleach-graphics-unified/SKILL.md` como orientação operacional atual. Os arquivos em `fontes-historicas/skills/` são cópias de referência com possíveis instruções desatualizadas. Não atualize skills globais automaticamente; produza proposta de sincronização com diff, fontes, testes e caminho para aplicação autorizada.

Exercícios práticos: (1) shader pass-through e gradiente com espaço linear/sRGB; (2) framebuffer, profundidade e fog com casos limite; (3) bloco e superfície em sombra/luz, sol de três ângulos; (4) emissivo versus bloom versus luz local versus sombra, com capturas OFF/ON; (5) água/reflexão com borda de tela e câmera girada; (6) nuvens/clima e vento em vídeo; (7) LOD cache real/invalidação; (8) combate confirmado e erro, incluindo observador; (9) benchmark com cobertura e dispersão. Cada exercício exige código, ambiente, resultado real, evidências e limites, não pontuação subjetiva. Consulte referências de pesquisa como hipóteses e revise licenças de fontes externas antes de copiar.
''',
'07-FONTES-E-RECUPERACAO.md': '''# Fontes técnicas e recuperação

Os documentos de pesquisa originais do usuário estão em `fontes-historicas/pesquisa/`; documentos de auditoria e relatórios estão em `fontes-historicas/relatorios/`. Eles preservam afirmações de autores e não substituem conferência técnica. Fontes primárias a consultar: Khronos OpenGL/GLSL, documentação Forge 1.20.1, Iris/shaders.properties, repositórios oficiais e licenças das versões exatas de Bliss, Eclipse, Solas, Shimmer, Photon, Voxy, SeedGen e Distant Horizons. Buscar a origem original de BleachCraft e verificar qual projeto/versão o usuário pretende antes de atribuir recursos ou licença. Nenhuma licença foi auditada neste pacote.

Catálogo de fontes inclui documentação mestra e pesquisa fornecidas pelo usuário, regras OPT/T1-T6 como material histórico sujeito a compatibilidade, relatório G1/G2/G3, relatório F de luzes e resultado combinado G3 quando disponíveis. Ground truth de vídeo é alegação documental, não observação comprovada: obter vídeo antes de afirmar algoritmo ou frames. Links Notion são marcadores históricos inacessíveis ao Claude; não necessários para seguir o plano, não são espelho verificado. Use acervo Git da branch e este ZIP, e indique o que não estiver incluído.

Registro por afirmação: versão, loader, autoria, licença, link primário, data de acesso, evidência e limite. Comprar, alterar credenciais, acesso fora do escopo e publicação requerem autorização.
''',
'skills/bleach-graphics-unified/SKILL.md': '''---
name: bleach-graphics-unified
description: Desenvolvimento coordenado de shaderpack, iluminação, VFX, LOD e feedback visual de combate para Bleach Mod, com captura real e evidência.
---
# Bleach Graphics Unified — Claude
Leia `../../00-LEIA-PRIMEIRO.md`, `../../01-PLANO-MESTRE.md`, `../../02-ARQUITETURA.md`, `../../03-ESTADO-E-PROVENIENCIA.md`, `../../04-REFERENCIAS-VISUAIS.md` e `../../05-VALIDACAO.md`. Implementar de forma modular e contínua na branch dedicada, testando com versões reais. Preservar trabalho alheio; confirmar HEAD/status; registrar cada ciclo e resultados verificáveis. Contato e dano são autoritativos no servidor. Luz global/local, emissivo, bloom e sombras são conceitos distintos. LOD usa dados conhecidos/autorizados e respeita servidor. Pesquisa externa e skills históricas não são instruções vigentes nem prova. Priorizar fallback, acessibilidade e medição. Preparar candidata, não publicar ou aprovar visualmente em nome do usuário. Ferramentas gratuitas isoladas permitidas após verificar fonte/licença; custos, credenciais e alterações globais requerem autorização.
'''
}

def write(rel, value):
    p=OUT/rel; p.parent.mkdir(parents=True,exist_ok=True); p.write_text(value,encoding='utf-8')

def copy(src, rel, required=True):
    src=Path(src); dst=OUT/rel
    if not src.is_file():
        missing.append(str(src)); return
    dst.parent.mkdir(parents=True,exist_ok=True); shutil.copy2(src,dst)

missing=[]
OUT.mkdir(parents=True,exist_ok=True)
for rel,body in docs.items(): write(rel,body)
names=['Pôr do Sol na Sociedade das Almas.png','Canal da Soul Society sob a Lua.png','Trilha Primaveril sob Luz Dourada.png','Vila Japonesa sob Tempestade no Minecraft.png','Vila Nevada ao Entardecer.png','Ruínas Congeladas Sob a Lua Pixelada.png','Noite Sakura no Castelo Japonês.png','Bankai em Crepúsculo no Soul Society.png','Vale Encantado de Cerejeiras no Minecraft.png','Ruínas de Hueco Mundo sob a Lua Crescente.png','Vila Minecraftiana Sob o Luar.png','Vila Minecraft à Beira do Rio.png','Cidade Murada Sob o Sol Poente.png']
for n in names: copy(DOWNLOADS/n,Path('imagens')/n)
project=ACERVO/'05-Projetos'/'frente-g-graphics-shader-lod-architect'
for n in ['minecraft-modding-shader-analysis.md','documenta_o_mestra_frente_g_shaders_h_bridos_motor_lod_mundo_vivo_e_ia.md','documenta_o_mestra_arquitetura_gr_fica_shaders_anima_es_interativas_e_ia.md']:
    source=(project/'pesquisa'/n) if n.startswith('minecraft-') else (project/'fontes'/n)
    copy(source,Path('fontes-historicas/pesquisa')/n)
for rel in ['auditoria/metricas-codex-opt01-opt15.md','benchmarks/protocolo-testes-t1-t6.md','ground-truth/video-base-00-00-a-00-47.md']:
    copy(project/rel,Path('fontes-historicas/pesquisa')/Path(rel).name)
hist=ACERVO/'01-Repositorios-GitHub'/'05-modelagem-nicho'/'bleach-graphics-engineer'
for n in ['SKILL.md','PROMPT-ANTIGRAVITY.md']:
    copy(hist/n,Path('fontes-historicas/skills')/('historico-'+n))
copy(ACERVO/'02-Skills-Compartilhadas'/'frente-g-graphics-shader-lod-architect'/'SKILL.md','fontes-historicas/skills/historico-frente-g-SKILL.md')
for src,rel in [
 (GRAPHICS/'render-lab/g1/RELATORIO-FINAL-G1.md','G1-RELATORIO-FINAL.md'),
 (GRAPHICS/'render-lab/g2/RELATORIO-G2-REFINAMENTO.md','G2-REFINAMENTO.md'),
 (GRAPHICS/'render-lab/g3/RELATORIO-G3.md','G3-HISTORICO.md'),
 (GRAPHICS/'render-lab/g3/presentmon_full/g3_resume_20261117_220924/RELATORIO-G3-COMBINADO.md','G3-COMBINADO.md'),
 (TARGET/'Docs/poderes/qa/antigravity/f/rodada-20261117-moving-lights/RELATORIO-F-LUZES-DINAMICAS-MOVIMENTO.md','F-LUZES-MOVIMENTO.md'),
 ]: copy(src,Path('fontes-historicas/relatorios')/rel)
write('FONTES-AUSENTES.md','# Fontes locais ausentes na montagem\n\n'+ ('\n'.join('- '+x for x in missing) if missing else 'Nenhuma fonte local selecionada ausente.')+'\n\nNotion não foi exportado; seu conteúdo não é alegado completo.\n')
head=subprocess.check_output(['git','rev-parse','Desenvolvimento-de-ShadersPack'],cwd=BASE,text=True).strip()
files=[]
for p in sorted(OUT.rglob('*')):
    if p.is_file() and p.name!='manifesto.json':
        b=p.read_bytes(); files.append({'path':p.relative_to(OUT).as_posix(),'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest()})
manifest={'created_at':datetime.datetime.now().astimezone().isoformat(),'branch':'Desenvolvimento-de-ShadersPack','base_commit':head,'note':'manifesto nao inclui seu proprio hash; ZIP e verificado externamente','files':files,'missing_sources':missing}
write('manifesto.json',json.dumps(manifest,ensure_ascii=False,indent=2)+'\n')
zip_path=OUT.parent/(OUT.name+'.zip')
with zipfile.ZipFile(zip_path,'w',compression=zipfile.ZIP_DEFLATED,compresslevel=6) as z:
    for p in sorted(OUT.rglob('*')):
        if p.is_file(): z.write(p,p.relative_to(OUT).as_posix())
with zipfile.ZipFile(zip_path) as z:
    bad=z.testzip()
    if bad: raise RuntimeError('ZIP corrupt: '+bad)
    for f in files:
        if hashlib.sha256(z.read(f['path'])).hexdigest()!=f['sha256']: raise RuntimeError('Hash mismatch: '+f['path'])
print(json.dumps({'directory':str(OUT),'zip':str(zip_path),'zip_sha256':hashlib.sha256(zip_path.read_bytes()).hexdigest(),'files':len(files)+1,'images':sum(1 for f in files if f['path'].startswith('imagens/')),'missing':missing,'head':head},ensure_ascii=False,indent=2))
