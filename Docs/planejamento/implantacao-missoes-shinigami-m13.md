# Implantação da campanha Shinigami até a Soul Society

10/11/2026. A ordem e os objetivos seguem M13/10.5–10.33. A implementação usa progresso pessoal, início deliberado e NPCs contextuais. Os chefes sem modelo ou ficha ficam bloqueados no ID reservado, conforme a escolha do usuário nesta entrega.

## O que o jogador faz

- Encontros oferecidos por NPC têm aceite e confirmação separados. A confirmação exige a mesma instância que ofereceu a missão, com ID, contexto e dimensão válidos.
- Encontros do diário têm aceite, deslocamento e início separado na área do alvo. Nas duas missões de Rukia na Soul Society, o início é seguido pela interação com a Rukia daquele local. Prisão e execução usam UUIDs e contextos diferentes.
- A bússola segue o NPC antes do início, o alvo vivo mais próximo no confronto e o próximo ponto ou alvo de treino nos percursos. Ao perder uma tentativa, o destino volta ao início. A vitória mostra o epílogo, limpa o destino e disponibiliza a próxima missão.
- A isca Quincy cria os três Hollows da definição existente. A morte de um alvo só conta para o dono e para a tentativa vigente. Perder um alvo sem crédito invalida a onda e permite reiniciar pelo mesmo Uryū. Num mundo sem essa instância conhecida, o servidor pode posicionar Uryū em terreno carregado após Grand Fisher.
- Conclusões das missões anteriores e etapas explicitamente retidas permanecem. Os arquivos canônicos v1 afetados recebem backup `.pre-stages.bak` e migram para v2. Uma tentativa antiga em andamento reinicia, e uma definição personalizada é preservada. Cliente e servidor usam o protocolo `2.39`.

## NPCs e encontros

`ID de NPC` é o ID usado pelo diário e pela bússola. O registro de entidade correspondente tem o formato `bleachmod:npc_<id>`. O ator hostil é separado e usa `bleachmod:<alvo>` na coluna de combate.

| Missão | Início | ID de NPC | QuestContext | Alvo ou atividade |
|---|---|---|---|---|
| MAIN-SUB-03 | Chad | `sado_yasutora` | `karakura_periquito` | `story_shrieker` pendente |
| MAIN-SUB-05 | Rukia | `rukia` | `karakura_cemiterio` | `story_grand_fisher` pendente |
| MAIN-SUB-06A | Uryū | `uryuu` | `karakura_isca` | `hollow` ×3 |
| MAIN-SUB-06B | Diário | `uryuu` | `karakura_menos` | `story_menos` pendente |
| MAIN-SUB-07 | Diário | `kon` | `karakura_prisao` | `story_renji_karakura` pendente |
| MAIN-SUB-PREP-01 | Urahara | `urahara` | `karakura_campo` | Perseguição e duelo |
| MAIN-SUB-08 | Urahara | `urahara` | `karakura_passagem` | Dangai, chegada e volta |
| MAIN-SS-01 | Jidanbō | `jidanbo` | `ss_portao` | `story_jidanbo` pendente |
| MAIN-SS-GANJU-01 | Ganju | `ganju` | `ss_rukongai` | `story_ganju` pendente |
| MAIN-SS-02 | Kūkaku | `kukaku` | `ss_canhao` | Esfera e lançamento |
| MAIN-SS-03A | Diário | `ikkaku` | `ss_chegada_ikkaku` | `story_ikkaku` pendente |
| MAIN-SS-03B | Diário | `yumichika` | `ss_chegada_yumichika` | `story_yumichika` pendente |
| MAIN-SS-04 | Diário | `uryuu` | `ss_jirobo` | `story_jirobo` pendente |
| MAIN-SS-05 | Hanatarō | `hanataro` | `ss_galerias` | Percurso pelas galerias |
| MAIN-SS-06 | Diário | `renji` | `ss_renji` | `story_renji_soul_society` pendente |
| MAIN-SS-07 | Diário | `kyoraku` | `ss_oitava` | `story_shunsui` pendente |
| MAIN-SS-08 | Diário | `kenpachi` | `ss_kenpachi` | `story_kenpachi_soul_society` pendente |
| MAIN-SS-09 | Diário | `rukia` | `ss_prisao` | Contato com Rukia |
| MAIN-SS-10 | Diário | `mayuri` | `ss_mayuri` | `story_mayuri` pendente |
| MAIN-SS-PREP-01 | Yoruichi | `yoruichi` | `ss_treino` | Circuito e alvo de treino |
| MAIN-SS-11A | Diário | `tosen` | `ss_tosen` | `story_tosen` pendente |
| MAIN-SS-11B | Diário | `komamura` | `ss_komamura` | `story_komamura` pendente |
| MAIN-SS-FRONT-01 | Diário | `soifon` | `ss_soifon` | `story_soifon` pendente |
| MAIN-SS-12 | Diário | `rukia` | `ss_execucao_rukia` | Libertação de Rukia |
| MAIN-SS-13 | Diário | `byakuya` | `ss_execucao_byakuya` | `story_byakuya` pendente. Uma tentativa contínua |

Posicione as instâncias no Overworld para `MAIN-SUB` e na dimensão `bleachmod:soul_society` para `MAIN-SS`. Estruturas podem salvar a tag `QuestContext` no NBT. Para configurar instâncias já colocadas, use o comando de operador existente. Exemplo para uma Rukia já posicionada na prisão, na Soul Society:

```mcfunction
/bleachnpc context @e[type=bleachmod:npc_rukia,sort=nearest,limit=1] ss_prisao
```

## Áreas das cinco atividades

Crie `bleachmod/campaign_sites.json` dentro do **save**. Inclua só as atividades com área montada. `/bleachreload quests` ou um reinício carrega a configuração junto às definições. A falta de configuração mantém a atividade pendente. Pontos são inteiros no formato `[x,y,z]` ou `[x,y,z,raio]`, em blocos. Marcadores de percurso devem ter volumes separados.

| Chave do save | Campos | Como validar a área |
|---|---|---|
| `shinigami_substitute:9` | `arena_radius`, `ururu_damage`, `urahara_damage` em HP | Campo perto do Urahara em `karakura_campo`, com chão e caminho de perseguição. Ururu usa 60 s nominais e falha a 30% da Vida máxima inicial ou menos. O relógio só avança com perseguição alcançável. A etapa de Ururu permanece aprovada se o duelo seguinte for perdido. |
| `shinigami_substitute:10` | `points`, `arrival`, `return_gate`, `return_arrival` | `points` seguem o trecho autorado que representa o Dangai no Overworld. `arrival` e `return_gate` ficam no Rukongai. `return_arrival` fica no Overworld. Prepare chão e espaço livres nas chegadas, um bloco real no portão e acesso caminhável até ele. A volta é voluntária pelo bloco, fora de combate, após a expedição. |
| `shinigami_soul_society:3` | `arena_radius`, `arrival`, `sphere` com `low`, `high`, `step`, `hold_ticks`, `drift_ticks` | `sphere` calibra a faixa em 0–100, o ajuste por botão, o intervalo de estabilidade e a cadência da queda de intensidade. Teste estabilidade com ajustes no diálogo e uma nova confirmação para viajar. O destino é um ponto seguro dentro do Seireitei. |
| `shinigami_soul_society:7` | `points` | Percurso em ordem por galerias autoradas. O último ponto representa a saída perto da prisão. |
| `shinigami_soul_society:13` | `points`, `finish_block`, `time_ticks` | Percurso cronometrado e acionamento do bloco final após os pontos. O cenário precisa oferecer os obstáculos e desníveis previstos. O tempo é configurado para aquele percurso. |

Exemplo de formato com números de laboratório. Substitua as coordenadas, os parâmetros e os destinos conforme o cenário real.

```json
{
  "shinigami_substitute:9": {"arena_radius": 18, "ururu_damage": 1, "urahara_damage": 1},
  "shinigami_substitute:10": {
    "points": [[12,64,10,2], [20,64,10,2]],
    "arrival": [100,72,20], "return_gate": [104,72,20], "return_arrival": [6,64,10]
  },
  "shinigami_soul_society:3": {
    "arena_radius": 5, "arrival": [140,72,20],
    "sphere": {"low": 25, "high": 45, "step": 10, "hold_ticks": 30, "drift_ticks": 40}
  },
  "shinigami_soul_society:7": {"points": [[150,66,20,2], [160,66,20,2]]},
  "shinigami_soul_society:13": {
    "points": [[170,72,20,2], [178,74,20,2]], "finish_block": [181,74,20], "time_ticks": 300
  }
}
```

A dimensão Soul Society precisa existir no save. O Modo História já declara essa dimensão. A travessia usa deslocamento real pelos pontos e a transferência ao chegar ao fim da rota. O lançamento usa a ação confirmada e uma chegada segura. Kōtotsu e Sōkyoku permanecem no contexto escrito, e não há missão adicional de Aizen. Os atores de treino têm seus próprios registros, `bleachmod:story_training_ururu` e `bleachmod:story_training_urahara`, separados dos NPCs persistentes. Ururu usa o visual provisório já adotado para a personagem.

Continuam pendentes o posicionamento no mapa definitivo, a apresentação visual do lançamento, a calibração dos percursos e dos atores de treino, os 17 chefes listados e o crédito cooperativo. A progressão normal ainda encontra o primeiro bloqueio em Shrieker. [Validação dos fluxos](../qa/quests/2026-11-10-campanha-m13/README.md).
