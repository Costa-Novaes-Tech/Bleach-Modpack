# Lista de conferência das poses (01/01/2027)

Vem do salvo nº 369, "12 termos para animar personagem". Só vi o resumo e a transcrição. Aqui os termos viram perguntas para o nosso corpo de blocos.

**O que o nosso corpo é:** seis peças duras. Não há joelho, cotovelo, punho nem rosto. A perna tem 0,70 bloco e gira só no quadril. Cabelo e roupa são da skin e não se mexem. O projeto não tem a biblioteca que dobra membros (não achei no `build.gradle`), e biblioteca nova é o último recurso.

**Use assim:** na ficha, só as linhas com ✅. No vídeo, um termo por vez, a meia velocidade.

| Termo | Dá? | O que fazemos | Como conferir |
|---|---|---|---|
| **1. Passo** (calcanhar, ponta) | ❌ | O andar é o do jogo. Só na investida desenhada a passada é nossa | Não cobrar |
| **2. Pé preso no chão** | ✅ | Do acerto ao fim da pose, os pés não mudam de lugar. Quem anda solta as pernas da pose, como já é | Marcar o pé na tela: anda menos de 0,06 bloco (1 pixel da skin) |
| **3. Ombro contra quadril** | ✅ | O tronco gira para um lado e a perna da frente é a do outro. No golpe, o quadril sai 1 tick antes do ombro | Parar no preparo: ombros e pernas em X, vistos de cima |
| **4. Passada que estica** | Metade | Com 55 graus por perna, o passo alcança 1,15 bloco. Mais rápido que isso é **salto**, e não passo | Entre duas pisadas, nenhum pé encosta no chão |
| **5. O que é solto chega depois** | ✅, só no que é nosso | Corrente, borla, bainha, asas, cauda, fitas. Atraso de 2 a 4 ticks, e passam um pouco do ponto | No tick em que o corpo para, a peça solta ainda anda |
| **6. Inclinar na curva** | ✅ | Investida que segue o olhar: o corpo tomba para dentro até 8 graus | Curva fechada de frente para a câmera |
| **7. Recolher antes** | ✅ | Tempos mínimos da [régua de fluidez](impacto-e-fluidez-2026-12-22.md): 3 no leve, 7 no pesado, 8 na técnica, 14 na ápice | No quadro do recolhimento, dá para dizer de que lado vem o golpe |
| **8. Parar no alto** | Metade | A queda é do servidor. Só a **pose** segura, por 3 ticks em volta do ponto mais alto | Três quadros seguidos com a mesma pose |
| **9. Pouso que absorve** | ✅ | Desce em 1 a 2 ticks, volta em 6. Andar cancela | O corpo desce **depois** de o pé tocar |
| **10. A mão encosta** | ✅ | Segunda mão no cabo, palma na lâmina, mão no olho. Sem cotovelo, é o ombro que se adianta | Aproximar: mão a menos de 0,10 bloco do cabo, em 1ª e 3ª pessoa |
| **11. Troca sem corte seco** | ✅ | Entra da pose **em que o corpo está**, em 1 a 2 ticks, e sai igual. `RyujinSealedChoreography` já faz em 0,8 tick | Começar parado, andando, correndo e no meio do golpe comum. Nenhum membro pula entre dois quadros |
| **12. O golpe viaja no corpo** | Metade | Não há boneco de física. O alvo inclina (`ImpactClock`), e numa pessoa a cabeça vem 1 tick depois do tronco | O tronco se mexe antes da cabeça. Nada se mexe antes do acerto |

## A conta que pega mais erro: descer sem joelho

Para o corpo descer sem o pé entrar no chão, as pernas têm de abrir. `descida = 0,72 x (1 - cosseno do ângulo)`. É a conta que `SignatureActionVisuals` já usa.

| Descer | Cada perna abre | Parece |
|---|---|---|
| 0,05 | 21 graus (0,37) | peso no chão |
| 0,12 | 34 graus (0,59) | base firme |
| 0,20 | 44 graus (0,76) | golpe pesado |
| 0,30 | 54 graus (0,95) | avanço baixo |
| 0,45 | 68 graus (1,19) | quase sentado de pernas abertas |

**"Joelho dobrado" e "agachado" não existem no nosso corpo.** Acima de 0,30, escolher: abrir mais as pernas, tombar o tronco ou aceitar o pé no chão escondido por pó ou laje.

**Onde isso já aparece nas fichas** (as quatro ainda estão no rascunho, em `~/bleach-rascunho`):
- Fogo, Investida 17 a 21: "agachado; desce 0,45". Pede 68 graus.
- Fogo, Leque 4: desce 0,20 com a perna a 0,60. Faltam 10 graus.
- Gelo, Corrente 8 a 18: desce 0,28 com a perna da frente a 0,80. Faltam 6 graus.
- Bankai da Hyōrinmaru: Ryūsenka 3, "joelho dobrado; desce 0,26"; Erupção 8 a 24, desce 0,35.
- Nozarashi liberada: dizia "dobra os joelhos" no Racha o Mundo e na Beba. Corrigido em 01/01/2027.

## Ordem de conferência de um golpe
1. Recolhe para o lado certo (7), com ombro contra quadril (3).
2. Pés presos (2) e descida que fecha a conta.
3. Mão no cabo (10).
4. Acerto: o alvo vai depois da lâmina (12).
5. O que é solto ainda anda (5).
6. Sai sem pulo (11), também quando o jogador anda no meio.
