# 05 — ATRIBUTOS E RECURSOS

> **Retorno de Combat State — 23/10/2026:** [M06a](06a-estado-de-combate.md), M06-CS-01A/B/C/D decididos. Envolvimento real inclui ataque evitado/apoio efetivo; perigo ambiental sem origem hostil não ativa o estado por si; saída exige cessar conflito/ameaça e respeitar encontro. A janela restante persiste nas transições pelo tempo de simulação, com contexto reavaliado. M05 continua responsável pelos efeitos sobre regeneração e calibração; ficar fora de combate não elimina condições próprias de recuperação nem concede regen offline. Não foram alteradas taxas, SP/Mastery ou implementação.

> **Direção vigente REV-SP-02 — 22/10/2026:** Spiritual Points compram **skills e transformações**, conforme esclarecimento explícito do usuário, usando Dragon Mine Z como referência para a compra. **Mastery é desenvolvida pela prática e não é comprada.** Requisitos/contexto disponibilizam a aquisição; SP paga a compra/desbloqueio; usar a capacidade depois segue os custos próprios de Energia/Stamina. [Contrato comum em M05/11.2](05-atributos-e-recursos.md#112-rev-sp-02--compra-de-skills-e-transformações-com-spiritual-points). Preços e exceções concretas permanecem nas fichas; a compra não pode ser removida genericamente por interpretação de M05/M06.

**Status:** `ESPECIFICADO CONCEITUALMENTE`  
**Módulo anterior:** `04-racas-e-origens.md`  
**Próximo módulo:** `06-habilidades-e-combate.md`

> **Revisão documental — 22/10/2026:** M05 mantém seu fechamento conceitual; M06/M07 já detalharam combate, Reiatsu e formas. As notas locais indicam os refinamentos, sem escolher novas fórmulas. Continuidade principal nesta rodada: revisão M01–M07, especialmente criação/continuidade de M04, antes de M08. [Revisão transversal de M01–M07](00-revisao-modulos-01-a-07-2026-10-22.md).

---

# 1. Objetivo do módulo

Este módulo define a fundação numérica e sistêmica do personagem.

Ele responde principalmente:

- quais são os atributos fundamentais;
- como esses atributos evoluem;
- quais recursos existem durante o combate;
- como Vida, Stamina e Energia Espiritual funcionam;
- como Reiryoku, Reiatsu e Reishi são representados;
- como treinamento prático interage com crescimento;
- qual é o papel da Mastery em relação aos atributos;
- como Battle Power resume a capacidade de combate;
- quais contratos os módulos posteriores deverão respeitar.

O objetivo é criar uma progressão longa, compreensível e expansível, permitindo que o jogador perceba crescimento durante dezenas ou centenas de horas sem transformar todos os sistemas em uma única barra de nível.

---

# 2. Princípios estruturais

## M05-P01 — Não existe nível global

**Estado:** `DECIDIDO`

O personagem não possui um único "nível" responsável por representar todo seu desenvolvimento.

Seu crescimento é distribuído entre:

- atributos;
- técnicas;
- Mastery;
- poder principal;
- formas;
- Jornada;
- vínculo;
- relações;
- conhecimento;
- equipamento;
- Battle Power como resumo.

Nenhum desses elementos deve substituir todos os outros.

---

## M05-P02 — Fundação universal, expressão diferente

**Estado:** `DECIDIDO`

Shinigami, Hollow/Arrancar, Quincy e Fullbringer utilizam a mesma fundação de atributos e recursos.

Isso não significa que as quatro raças funcionarão da mesma forma.

A regra é:

> **mesma linguagem sistêmica, experiências raciais diferentes.**

Uma raça não receberá automaticamente um sexto atributo ou uma nova barra apenas porque possui uma mecânica particular.

Suas diferenças deverão surgir principalmente através de:

- técnicas;
- passivas;
- capacidades raciais;
- poderes principais;
- formas;
- interações especiais com os recursos universais.

---

## M05-P03 — Especialização não é permanente

**Estado:** `DECIDIDO`

O jogador decide **o que desenvolver primeiro**, não aquilo que ficará permanentemente proibido de desenvolver.

Um personagem pode inicialmente priorizar:

- Potência;
- Resistência;
- Reserva;
- determinada técnica;
- determinado estilo de combate.

Entretanto, com tempo e dedicação suficientes, poderá desenvolver todas as capacidades compatíveis com seu caminho.

Portanto:

> **build representa prioridade atual de investimento e treinamento, não classe permanente.**

Isso também vale para técnicas.

Um Shinigami pode, eventualmente, tornar-se extremamente competente em Zanjutsu, Hakuda, Hohō e Kidō se realmente treinar todas essas áreas.

O mesmo princípio vale às demais raças.

Isso não remove restrições ligadas ao **poder canônico principal** do personagem. Dominar todas as técnicas disponíveis ao seu caminho não significa acumular todas as Zanpakutō, Schrift, Resurrección ou Fullbrings existentes.

---

> **Revisão REV-ATR-01 — DECIDIDO pelo usuário em 18/12/2026.** A Potência única **não será adotada**. Motivo dado pelo usuário: com um só atributo de força, o personagem ficaria forte em tudo ao mesmo tempo, e a escolha de especialização perderia sentido. Modelo vigente:
>
> - **Base comum a todas as raças:** Vitalidade, Resistência, Reserva e Controle, como descritos abaixo.
> - **Estilos próprios de cada raça**, comprados com SP no lugar da Potência. Shinigami: Zanjutsu, Hakuda, Kidō e, depois, Hohō (o Zankensōki). Os estilos de Quincy, Hollow/Arrancar e Fullbringer serão definidos quando cada raça for trabalhada.
> - O M05-P03 continua valendo: com tempo, o personagem pode desenvolver todos os estilos compatíveis com seu caminho.
> - O código atual já usa Zanjutsu, Hakuda e Kidō como atributos comprados, então **não há migração** de saves para isso.
>
> Esta revisão substitui a Potência do quadro abaixo e qualifica o REV-M02-02 para os estilos. O texto original fica preservado como histórico. Registro: [auditoria P0](../planejamento/auditoria-p0-progressao-2026-12-18.md).

# 3. M05-01 — Atributos Fundamentais

Existem **cinco atributos universais**.

| Atributo | Função principal |
|---|---|
| **Potência** | Capacidade bruta de produzir força e efeito através de ataques e técnicas |
| **Vitalidade** | Capacidade corporal/espiritual de permanecer vivo; fundamento principal da Vida |
| **Resistência** | Capacidade de suportar agressões e esforço; influencia mitigação de dano e Stamina |
| **Reserva** | Quantidade de poder espiritual disponível; fundamento da Energia Espiritual |
| **Controle** | Eficiência, precisão e capacidade de controlar o próprio poder espiritual |

---

# 4. Potência

**Estado:** `DECIDIDO`

Potência representa a capacidade bruta do personagem de produzir força ou efeito.

Ela não significa simplesmente "força física".

Dependendo da ação, pode contribuir para:

- ataques físicos;
- ataques espirituais;
- Cero;
- Kidō ofensivo;
- técnicas de Zanpakutō;
- técnicas Quincy;
- Fullbrings;
- poderes especiais.

Cada técnica futura decidirá quanto Potência importa para seu funcionamento.

Potência continua sendo a **principal fonte universal de força bruta**.

Mastery pode aumentar moderadamente a eficácia de uma técnica, mas não substitui Potência.

---

# 5. Vitalidade

**Estado:** `DECIDIDO`

Vitalidade representa principalmente a capacidade do personagem de permanecer vivo e funcional.

Sua principal relação é:

```text
Vitalidade
    ↓
Vida máxima
```

Vitalidade não representa diretamente redução percentual de dano.

Essa função pertence principalmente à Resistência.

Portanto, é possível existir:

- personagem com muita Vida, mas pouca mitigação;
- personagem com Vida moderada, mas grande mitigação.

---

# 6. Resistência

**Estado:** `DECIDIDO`

Resistência possui **duas funções fundamentais**.

```text
Resistência
    ├── Stamina máxima
    └── redução percentual de dano
```

Ela representa:

- capacidade de sustentar esforço;
- robustez;
- capacidade de continuar executando ações exigentes;
- capacidade de suportar agressões.

### Contrato de balanceamento

A redução de dano **não deverá crescer linearmente até 100%**.

A fórmula futura deverá utilizar:

- retornos decrescentes;
- limite efetivo;
- curva controlada.

Portanto:

```text
Resistência 10.000
≠
100% de redução de dano
```

A relação entre Resistência e Stamina também poderá utilizar uma curva própria.

A fórmula exata é `PENDENTE`.

---

# 7. Reserva

**Estado:** `DECIDIDO`

Reserva representa a capacidade total do personagem de armazenar/disponibilizar poder espiritual.

Sua principal relação é:

```text
Reserva
    ↓
Energia Espiritual máxima
```

Reserva responde:

> **Quanto poder espiritual eu tenho disponível?**

Ela não responde:

> **Quão bem eu utilizo esse poder?**

Essa segunda pergunta pertence ao Controle.

---

# 8. Controle

**Estado:** `DECIDIDO`

Controle representa eficiência, precisão e domínio geral sobre o próprio poder espiritual.

Pode participar de sistemas como:

- eficiência energética;
- precisão de técnicas;
- manutenção de habilidades;
- controle de liberações;
- controle de Reiatsu;
- supressão da presença espiritual;
- percepção espiritual;
- utilização refinada de poderes.

Controle não substitui Mastery.

Exemplo:

```text
Controle 90
Shunpo Mastery 10
```

O personagem possui ótimo controle espiritual geral, mas ainda é iniciante em Shunpo.

---

# 9. Escala dos atributos

## M05-01A — Limite base

**Estado:** `DECIDIDO`

Cada atributo possui escala oficial de:

```text
1 → 10.000
```

Aplicável a:

```text
Potência       1 → 10.000
Vitalidade     1 → 10.000
Resistência    1 → 10.000
Reserva        1 → 10.000
Controle       1 → 10.000
```

O valor `10.000` é uma decisão de game design.

Ele fornece granularidade suficiente para:

- progressão longa;
- diferenças pequenas e grandes entre personagens;
- custos progressivos;
- treinamento frequente;
- endgame prolongado.

O teto técnico poderá futuramente ser configurável, mas o balanceamento oficial deverá utilizar **10.000 como referência**.

---

## M05-01B — Atributo não equivale diretamente a percentual

**Estado:** `DECIDIDO`

Valores altos não serão convertidos de forma linear em bônus absurdos.

Exemplo:

```text
Potência 10.000
≠
+10.000% de dano
```

Cada sistema derivado deverá possuir sua própria curva.

Exemplos:

- Potência → curva de dano;
- Vitalidade → curva de Vida;
- Resistência → curva de Stamina;
- Resistência → curva de mitigação;
- Reserva → curva de Energia;
- Controle → curva de eficiência.

As fórmulas são `PENDENTES`.

---

# 10. Crescimento dos atributos

## M05-01C — Progresso integrado

**Estado:** `DECIDIDO`

Cada atributo possui um único progresso em direção ao próximo ponto.

Exemplo:

```text
RESISTÊNCIA 2.438

Progresso para 2.439

███████░░░
70%
```

Esse progresso pode ser alimentado de duas maneiras:

```text
              PRÓXIMO PONTO
                    ↑
        ┌───────────┴───────────┐
        │                       │
 Spiritual Points          prática válida
    PRINCIPAL                 SECUNDÁRIA
```

Não existirão dois níveis independentes como:

```text
Resistência Rank 30
XP de Resistência nível 17
```

Existe somente:

```text
Resistência 2.438
+ progresso para 2.439
```

---

# 11. Spiritual Points

**Estado:** `DECIDIDO`

`Spiritual Points` e `Pontos de Treinamento` referem-se, neste estágio de documentação, à mesma moeda transversal.

A nomenclatura final apresentada ao jogador poderá ser definida posteriormente.

Sua função atual é:

> **ser a principal ferramenta de decisão do jogador para desenvolver atributos.**

Spiritual Points fornecem a maior contribuição ao crescimento dos atributos.

O jogador escolhe onde investir.

## 11.1. REV-SP-01 — Spiritual Points permanecem na base de compras

> **Esclarecimento posterior:** REV-SP-02, seção 11.2, explicita que **skills e transformações são compradas com SP**. O cuidado anterior de não presumir uma taxa universal não pode ser usado para excluir transformações da base de compras. Mastery permanece não comprável.

**Estado:** correção explícita de direção pelo usuário em 22/10/2026, posterior à revisão transversal. **Fala registrada:** “Mas ainda sim vamos utilizar de pontos sim para comprar as coisas, spiritual points, isso está na base do jogo”.

**Direção vigente:** Spiritual Points continuam sendo moeda estrutural para compras e investimento na progressão. O desenvolvimento de atributos permanece parte dessa função; não se deve restringir genericamente a moeda aos atributos nem classificar a compra de técnicas/habilidades, por si só, como uma regra errada a remover. Conteúdos compráveis continuam precisando de disponibilidade e requisitos próprios.

Esta correção substitui a interpretação da revisão transversal REV-01 que tratava a compra de técnicas como superada de forma geral. Qualifica M05/REV-M02-04 e as notas derivadas em M01/M02/M04/M06: separar aprendizado e domínio não exige eliminar o componente de compra. O registro anterior permanece histórico.

| Camada | Papel preservado / limite |
|---|---|
| Disponibilidade e acesso | Origem, fundamentos, fonte, mentor/contexto ou conquista podem abrir o conteúdo; não basta saldo para ignorar uma incompatibilidade ou prova prevista |
| Compra / investimento | Spiritual Points pagam o componente comprável do atributo, técnica, habilidade ou melhoria cuja ficha assim definir. Não presumir que apenas atributos admitem compra |
| Proficiência e Mastery | Prática e domínio continuam próprios; a correção não autorizou comprar Mastery ou restaurar um segundo Level paralelo. A compra de uma técnica não a entrega dominada |
| Grandes marcos | Requisitos específicos de M07 continuam. Não foi decidido por esta fala que toda evolução, forma ou marco ganha automaticamente uma taxa universal de SP |
| Uso em combate | Compra/desbloqueio é diferente de executar a capacidade. Stamina, Energia Espiritual, manutenção, preparo e recuperação já aprovados não se tornam cobranças de SP por uso |
| Catálogo e economia | Quais componentes são compráveis, preços, fontes, reembolso e pontos de compra ficam explícitos nas fichas e módulos responsáveis. Nenhuma tabela ou fórmula foi escolhida nesta correção |

**Exemplo de conciliação, não regra universal para toda técnica:** uma fonte/contexto disponibiliza uma técnica comprável; o jogador cumpre seus requisitos, investe Spiritual Points e passa a desenvolvê-la pela prática. Outras aquisições próprias já aprovadas não recebem taxa retroativa automaticamente.

**Recomendação de direção:** manter pontos, aprendizado e prática com funções claras. A discussão seguinte deve conciliar os conteúdos de M05/M06/M07 com essa base, agrupando regras de compra e suas exceções; não retirar a economia de pontos nem criar uma quest/mentor obrigatório por técnica.

## 11.2. REV-SP-02 — Compra de skills e transformações com Spiritual Points

**Estado: DECIDIDO por esclarecimento explícito do usuário em 22/10/2026.** Complementa REV-SP-01 e qualifica as revisões anteriores sobre compras de técnicas e grandes marcos. **Fala registrada:** “não é para a compra de mastery não, é para comprar skills, transformações do mesmo jeito que o dragon mine z por exemplo”.

**Regra comum:** Spiritual Points são utilizados para comprar **skills e transformações**, além do investimento nos atributos já previsto. A compra de skills/formas é parte estrutural do modelo de progressão; não deve ser reduzida a uma possibilidade excepcional de alguma ficha. **Mastery permanece separada: cresce pelo uso, prática e treinamento apropriados, sem compra por SP.**

```text
requisitos de acesso/contexto cumpridos
            ↓
skill ou transformação disponível para aquisição
            ↓
compra/desbloqueio com Spiritual Points
            ↓
uso conforme requisitos, Energia/Stamina e fases da capacidade
            ↓
domínio desenvolvido pela prática → Mastery
```

| Assunto | Contrato vigente |
|---|---|
| Skills | Compra de aquisição/desbloqueio com SP, observando disponibilidade e requisitos da capacidade. Conhecer uma fonte ou alcançar preparo não torna automaticamente toda aquisição gratuita |
| Transformações | Compra de aquisição/desbloqueio com SP. Vínculo, prova, condição racial e outros requisitos aprovados podem abrir essa compra; não são genericamente substituídos por saldo de pontos |
| Mastery | Não comprável. Compra entrega acesso à capacidade, não o domínio máximo. Mastery anterior pertinente pode continuar como requisito de um estágio posterior |
| Repetição da compra | Comprar/desbloquear é separado de cada ativação. Encerrar uma forma, morrer ou desconectar não apaga a compra nem cobra novamente só para recuperar um desbloqueio persistente. Requisitos de uso/condições especiais continuam próprios |
| Ativação e manutenção | Stamina/Energia e momentos de cobrança de M06/M07 permanecem custos de execução, separados de SP. “Sem custo ao evoluir”, “sem manutenção básica” ou “Energia ao concluir” não significam, por si só, ausência de compra de aquisição |
| Conteúdo especial | Recompensa direta, capacidade inicial/inata, evolução permanente e qualquer exceção precisam de cobertura explícita na conciliação das fichas. Não criar agora taxa por cada golpe, salto ou ação fundamental, nem tornar exceção em eliminação geral da compra de skills/transformações |
| Economia e apresentação | Catálogo, preços, momento/local de compra e eventuais melhorias compráveis precisam de especificação em M05/M06/M07/M08/M14/M15. Não foi definida aqui uma fórmula ou cópia integral de níveis/menus do outro mod |

**Aplicação aos contratos existentes:** M01/D04, M02/PRG-06 e M04/Q11/F5 voltam a ser lidos preservando seu componente de compra. M05/REV-M02-04/05 e trechos de M06/M07 que descartavam genericamente pontos na aquisição ficam qualificados por REV-SP-02. Ausência de segundo rank obrigatório/compra de Mastery não proíbe comprar o desbloqueio da skill ou forma. Repertório como apresentação não precisa ser removido para existir uma compra.

**Conciliação ainda necessária:** fichas de skills e formas devem declarar requisitos → disponibilidade de compra → débito único/registro da aquisição → requisitos/custos de uso → domínio. Os perfis operacionais já aprovados permanecem; a camada econômica de aquisição precisa ser conciliada antes de declarar a ficha executável. Não se consideram preços ou exceções resolvidos por esta nota. Reacesso/troca Fullbring e consequências especiais continuam com seus contratos; não presumir recompra, refund ou respec sem regra própria.

**Referência local consultada:** [Sistema de Habilidades herdado do Dragon Mine Z](../arquitetura/05-sistema-habilidades.md), seções “Skills vs Techniques”, “Fluxo de funcionamento” e “Ciclo de vida”; [Sistema de Evolução](../arquitetura/04-sistema-evolucao.md), “Requisitos de transição” e “Unlock de longo prazo”. A documentação da engenharia reversa do original descreve TP comprando skills/form-skills e Mastery como registro separado. É referência histórica local (original 2.1.3), não verificação da versão mais recente do Dragon Mine Z. Não importar números, Mastery passiva/AFK, recompensas que maximizam domínio ou regras de Dragon Ball apenas por usar o mesmo princípio de compra.

## 11.3. M11-01A — Comércio material separado da progressão — 23/10/2026

**DECIDIDO. Resposta:** “Comércio material; SP para progressão (recomendado)”. [M11/8.1](11-itens-e-economia.md#81-m11-01a--comércio-material-sp-para-progressão--decidido) coordena a regra: comida, materiais e reposições negociados no comércio comum usam itens/moeda material, sem gastar SP. Atributos, skills e transformações continuam no circuito de SP; Mastery pela prática e Energia/Stamina no uso, conforme REV-SP-02/M06/M07. Comprar ou receber equipamento não entrega a skill, e a compra da skill não fornece automaticamente seu instrumento.

Moeda/preço, primeira obtenção, estoques, transferência/conversão e reposição concreta continuam nas fichas; não inferir entrega gratuita ou equivalência de SP com dinheiro. Retorno dirigido M05/M11 tem escolhas gerais de alimentação/fome e recursos ao renascer decididas em 17.1–17.3; fichas de taxas/quantidades e integração continuam antes de especificar consumíveis como executáveis.

---

# 12. Crescimento por prática

**Estado:** `DECIDIDO`

O uso legítimo de um atributo também concede uma pequena quantidade de progresso.

Essa contribuição deverá ser significativamente menor que o investimento principal de Spiritual Points.

Objetivo:

> fazer o personagem melhorar lentamente naquilo que realmente pratica.

Exemplos conceituais:

| Atributo | Prática válida |
|---|---|
| Potência | produzir ataques/efeitos relevantes contra desafios apropriados |
| Vitalidade | sobreviver a situações legítimas de pressão e perigo |
| Resistência | suportar/mitigar golpes apropriados ou sustentar esforço relevante |
| Reserva | gastar Energia Espiritual em situações úteis |
| Controle | executar técnicas de maneira eficiente, manter poderes e cumprir treinos de precisão |

Um mesmo acontecimento pode fornecer pequenas quantidades de progresso a mais de um atributo.

Exemplo:

```text
jogador recebe um golpe relevante
        ↓
pequeno progresso em Vitalidade
+
pequeno progresso em Resistência
```

A distribuição exata será definida posteriormente.

---

# 13. Custo crescente

**Estado:** `DECIDIDO`

Quanto maior um atributo, mais difícil será obter o próximo ponto.

O crescimento deverá afetar:

- custo em Spiritual Points;
- quantidade de prática necessária.

Conceitualmente:

```text
200 → 201
barato

2.000 → 2.001
mais caro

5.000 → 5.001
caro

9.900 → 9.901
extremamente caro
```

A curva matemática é `PENDENTE`.

O objetivo é permitir que todos os atributos possam ser maximizados sem tornar isso trivial.

---

# 14. Compra em lote

**Estado:** `DECIDIDO EM PRINCÍPIO`

A interface deverá permitir investimentos múltiplos para evitar milhares de cliques.

Exemplo:

```text
+1
+10
+100
+quantidade maior
```

As opções exatas pertencem à interface futura.

A compra múltipla deverá calcular o custo real de todos os pontos intermediários.

Exemplo:

```text
comprar 3.201 → 3.300

custo =
custo de 3.201
+ custo de 3.202
+ ...
+ custo de 3.300
```

Não deverá existir desconto implícito por compra em lote.

---

# 15. Anti-exploit da progressão

**Estado:** `DECIDIDO`

Prática válida deverá considerar contexto.

Não devem funcionar como fontes eficientes de crescimento:

- causar dano proposital em si mesmo;
- receber golpes fracos infinitamente;
- utilizar aliados como farm;
- correr em círculos indefinidamente;
- esvaziar Energia Espiritual sem objetivo;
- permanecer utilizando uma habilidade AFK;
- atacar entidades sem risco apenas para acumular treinamento.

O sistema futuro poderá utilizar:

- ameaça relativa;
- variedade de ações;
- retornos decrescentes;
- limites contextuais;
- risco;
- estado de combate;
- desafios específicos.

Os mecanismos exatos pertencem à implementação/balanceamento.

---

# 16. M05-02 — Recursos de combate

Existem três recursos universais:

| Recurso | Principal relação |
|---|---|
| **Vida** | Vitalidade |
| **Stamina** | Resistência |
| **Energia Espiritual** | Reserva |

Todos os caminhos raciais utilizam os três.

---

# 17. Vida

**Estado:** `DECIDIDO`

Vida representa a integridade atual do personagem.

```text
Vitalidade
    ↓
Vida máxima
```

### Regeneração

- regeneração natural lenta;
- estado de combate reduz ou suspende fortemente a regeneração natural;
- técnicas, poderes, itens ou características específicas poderão alterar essas regras.

Vida não deverá retornar rapidamente durante uma luta apenas pelo passar do tempo.

### Vida igual a zero

```text
Vida = 0
↓
derrota/morte normal de gameplay
```

Morrer normalmente não altera raça, origem ou natureza espiritual narrativa do personagem.

---

## 17.1. Retorno M05/M11 — efeito da comida comum — 23/10/2026

**M11-02A DECIDIDO**, em [M11/12.5](11-itens-e-economia.md#125-m11-02a--decidido--alimentação-comum-e-recursos). Resposta: “Comida comum sem recarga de recursos (recomendado)”. Alimento comum compatível repõe alimentação/saciedade, sem recarga direta de Vida/Stamina/Energia ao consumir nem aceleração direta de Energia fora de combate; a recuperação normal elegível continua nos ritmos próprios. Alternativa de acelerar Energia por comida comum não adotada. Isso não implementa a integração ou escolhe taxas.

**M11-02B DECIDIDO**, em [M11/12.6](11-itens-e-economia.md#126-m11-02b--decidido--alimentação-dos-corpos-humanos-jogáveis). Resposta: “Preservar alimentação e fome nos corpos humanos (recomendado)”. Quincy e Fullbringer em corpo humano material mantêm alimentação/barra de fome vanilla, separadas de Stamina/Energia e com recuperação de Vida conforme M05. Sem dieta comum a todos os corpos por associação.

**M11-02C DECIDIDO COM AJUSTE**, em [M11/12.7](11-itens-e-economia.md#127-m11-02c--decidido-com-ajuste--alimentação-shinigami-em-corpo-espiritual): Shinigami em corpo espiritual também aceitam comida vanilla para nutrir a barra existente. Alimentos específicos podem nutrir e ter funções adicionais conforme a obra e sua ficha; não ganham todos o mesmo efeito. Resposta literal no M11/histórico. Mantém 02A e recuperação de M05.

**M11-02D DECIDIDO**, em [M11/12.8](11-itens-e-economia.md#128-m11-02d--decidido--nutrição-ambiental-hollow). Resposta em 23/10/2026: “Nutrição ambiental em Hueco Mundo (recomendado)”. Hollow comum inicial nutrido pelo ambiente de Hueco Mundo enquanto simulado; sem necessidade de comida recorrente ali, cura direta, reposição de Stamina/Energia ou avanço evolutivo. ITEM-S10 sustenta o caso geral; o recorte no estágio inicial é adaptação aprovada.

**M11-02E DECIDIDO**, em [M11/12.9](11-itens-e-economia.md#129-m11-02e--decidido--alimentação-hollowarrancar-e-função-nutricional-da-devoração). Resposta em 23/10/2026: “Comida comum + devoração nutritiva (recomendado)”. Os perfis restantes Hollow/Arrancar usam a barra de fome existente e comida vanilla; devoração evolutiva já elegível também repõe saciedade. Sem nova lista de presas, cura/refill de recursos ou regressão racial. Não concede evolução Arrancar nem estende o sustento ambiental além de 02D.

02A define o efeito comum; 02B–E cobrem os perfis jogáveis humanos indicados, Shinigami e Hollow/Arrancar. M11-03A/B decidiram em 28/10/2026 a condição nutricional da recuperação e as consequências gerais da fome, em 17.2. Limiares e taxas/quantidades permanecem por fechar; recursos ao renascer foram decididos depois em 04A/17.3. Outros corpos futuros precisam de cobertura explícita. M05 coordena essas regras; M11 os consumíveis/fontes. Técnicas de cura, comidas especiais, maçãs douradas e poções não recebem proibição de efeitos por associação. Não mudar gamerules globais, custos ou taxas nesta tarefa documental.

## 17.2. Retorno M05/M11 — recuperação e fome — DECIDIDO — 28/10/2026

**Propostas de 23/10/2026, aprovadas em 28/10/2026.** Respostas literais: 1. “Sim”; 2. “Concordo com a recomendação”. [Perguntas apresentadas e aplicação](historico/2026-10-28-decisoes-m11-03ab-recuperacao-e-inanicao.md). As alternativas abaixo são históricas, não perguntas pendentes.

| Decisão | Regra aprovada | Alternativa não adotada |
|---|---|---|
| [M11-03A](11-itens-e-economia.md#1210-m11-03a--decidido--nutrição-e-recuperação-natural) | Recuperação natural lenta de Vida exige nutrição suficiente e mantém as restrições de combate; Stamina/Energia continuam com seus critérios, sem bloqueio só por fome | Recuperação natural de Vida sem condição nutricional |
| [M11-03B](11-itens-e-economia.md#1211-m11-03b--decidido--consequências-da-fome-no-survival) | Fome baixa impede corrida comum; barra vazia causa inanição conforme dificuldade, podendo matar no Difícil; não bloqueia toda ação por si | Mesmo bloqueio de corrida, sem dano de inanição |

Sustento de 02D conta como nutrição no perfil aprovado, sem cura direta; devoração de 02E preserva elegibilidade. Comida comum não cria cura rápida adicional. Caminhada, ataques, Dodge e técnicas de mobilidade conservam seus requisitos/fases/recursos; fome não retira estágios nem reduz automaticamente atributos. Taxas, limiares, tratamento por dificuldade e integração Java 1.20.1/gamerules continuam por ficha antes da implementação. Perigo de fome sem agressor não é Combat State por si, conforme M06a; perigo em curso ainda pode impedir uma operação. Creative/Spectator não herdam obrigação alimentar. Nenhuma alteração de runtime ou cenário de jogo executado nesta aprovação documental.

## 17.3. Retorno M05/M11 — recursos ao renascer — DECIDIDO — 28/10/2026

[M11-04A](11-itens-e-economia.md#1212-m11-04a--decidido--recursos-ao-renascer-após-morte-comum) aprovado em 28/10/2026. Resposta literal: “Vida, Stamina, Energia e fome cheias (recomendado)”. Vida/Stamina/Energia retornam cheias nos limites válidos do corpo-base permanente e a barra de fome retorna cheia no renascimento após morte comum. Saciedade oculta inicial ainda precisa de ficha; não implica saturação máxima. Alternativa não adotada: Vida/fome cheias, Stamina/Energia parciais e recuperação normal. [Pergunta e aprovação](historico/2026-10-28-proposta-m11-04a-recursos-ao-renascer.md).

M10 preserva local/corpo, M07 encerra manifestações temporárias e conserva consequências especiais; M06/M06a mantêm os tempos legítimos. A decisão não concede recuperação de poder suspenso, reparo de Bankai, itens/XP, imunidade ou uma vida em Hardcore. Login, viagem, sono e correção de posição não recebem esse abastecimento. Saciedade inicial e integração executável precisam de ficha; nenhuma alteração de recursos ou testes realizada.

---

# 18. Stamina

> **Detalhamento posterior — M06-06B/C:** guarda básica usa Postura separada. Bloquear um golpe não cobra automaticamente Postura e Stamina simultaneamente; custo de Stamina em uma defesa/técnica exigente precisa de regra própria. A lista de usos possíveis abaixo não duplica a cobrança da guarda.

**Estado:** `DECIDIDO`

Stamina representa capacidade de esforço.

```text
Resistência
    ↓
Stamina máxima
```

Pode ser consumida por:

- corrida;
- esquiva;
- bloqueios exigentes;
- ataques físicos intensos;
- sequências;
- técnicas corporais;
- movimentação espiritual.

As técnicas equivalentes de movimentação utilizam Stamina como recurso principal:

| Caminho | Técnica |
|---|---|
| Shinigami | Shunpo |
| Hollow/Arrancar | Sonído |
| Quincy | Hirenkyaku |
| Fullbringer | Bringer Light |

Isso não significa custos ou comportamentos idênticos.

---

# 19. Regeneração de Stamina

**Estado:** `DECIDIDO`

Stamina é um recurso de **ciclo curto**.

Depois que o jogador reduz ou interrompe esforço intenso:

```text
esforço termina
↓
pequeno intervalo
↓
Stamina começa a regenerar
```

Ela deverá regenerar mais rapidamente que Energia Espiritual.

O objetivo é produzir ritmo de combate:

```text
ação
→ gasto
→ reposicionamento
→ recuperação
→ nova ação
```

---

# 20. Exaustão

**Estado:** `DECIDIDO`

Quando:

```text
Stamina = 0
```

o jogador entra temporariamente em **Exaustão**.

Ele continua capaz de:

- caminhar;
- realizar ações básicas;
- utilizar técnicas que não dependam de Stamina;
- defender-se basicamente.

Ficam temporariamente limitados:

- sprint;
- esquivas intensas;
- Shunpo;
- Sonído;
- Hirenkyaku;
- Bringer Light;
- determinadas técnicas físicas exigentes.

Não haverá, por padrão, uma penalidade longa adicional após zerar Stamina.

A própria falta do recurso já representa a consequência.

---

# 21. Energia Espiritual

**Estado:** `DECIDIDO`

Energia Espiritual é o recurso utilizado pelas manifestações sobrenaturais do personagem.

```text
Reserva
    ↓
Energia Espiritual máxima
```

Pode alimentar:

- Kidō;
- Cero;
- Bala;
- técnicas de Zanpakutō;
- técnicas Quincy;
- Fullbring;
- capacidades espirituais;
- poderes canônicos;
- determinadas formas, quando definido no M07.

---

# 22. Regeneração de Energia Espiritual

**Estado:** `DECIDIDO`

Energia Espiritual possui ciclo mais estratégico que Stamina.

Ela poderá regenerar durante combate, porém de forma reduzida.

Conceitualmente:

```text
STAMINA
→ regeneração rápida
→ recurso de curto prazo


ENERGIA ESPIRITUAL
→ regeneração mais lenta
→ recurso estratégico
```

A taxa exata é `PENDENTE`.

---

# 23. Energia Espiritual igual a zero

**Estado:** `DECIDIDO`

Quando:

```text
Energia Espiritual = 0
```

o personagem:

- continua podendo caminhar;
- continua podendo lutar fisicamente;
- continua utilizando Stamina;
- continua capaz de sobreviver.

Entretanto:

- técnicas dependentes de Energia Espiritual ficam indisponíveis;
- capacidades dependentes dela deixam de funcionar.

O comportamento de Bankai, Resurrección, Vollständig, formas Fullbring ou outros estados ao zerar Energia pertence ao `M07 — Transformações e Domínio`.

---

# 24. Estado de combate

## M05-02B — Combat State

**Estado:** `DECIDIDO`

O jogo terá um estado interno de combate.

Pode ser ativado conceitualmente por:

- causar dano;
- receber dano;
- entrar em confronto relevante.

```text
confronto relevante
        ↓
   EM COMBATE
```

Depois de determinado período sem conflito:

```text
EM COMBATE
    ↓
sem conflito
    ↓
FORA DE COMBATE
```

O estado de combate influencia principalmente regeneração.

Tempo e regras exatas são `PENDENTES`.

---

# 25. Tipos de consumo

**Estado:** `DECIDIDO`

Uma técnica poderá consumir:

```text
Stamina

OU

Energia Espiritual

OU

Stamina + Energia Espiritual
```

O custo depende da natureza da técnica.

O M05 não define custo individual de habilidades.

Essa responsabilidade pertence ao M06.

---

# 26. Recursos e diferenças raciais

**Estado:** `DECIDIDO`

As quatro raças utilizam os mesmos três recursos.

Suas diferenças surgem pela maneira como suas capacidades interagem com esses recursos.

| Sistema | Shinigami | Hollow/Arrancar | Quincy | Fullbringer |
|---|---|---|---|---|
| Vida | universal | universal | universal | universal |
| Stamina | universal | universal | universal | universal |
| Energia Espiritual | universal | universal | universal | universal |
| movimento | Shunpo | Sonído | Hirenkyaku | Bringer Light |
| característica especial | amplitude técnica | corpo/evolução | Reishi ambiental | poder individual |

Nenhuma raça recebe uma barra adicional apenas para manter simetria.

---

# 27. Transformações e recursos

**Estado:** `DECIDIDO`

Transformações não criam uma barra universal própria por padrão.

Não existirão automaticamente:

```text
Barra de Bankai
Barra de Resurrección
Barra de Vollständig
```

Uma forma poderá modificar:

- atributos;
- custos;
- regeneração;
- técnicas disponíveis;
- consumo de Stamina;
- consumo de Energia;
- Battle Power.

Os detalhes pertencem ao M07.

---

# 28. Mastery — contrato recebido pelo M05

Embora o catálogo e implementação das técnicas pertençam ao M06, o M05 define sua relação com atributos e recursos.

## M05-M01 — Mastery não usa Spiritual Points

**Estado:** `DECIDIDO`

Spiritual Points não aumentam Mastery.

Depois que uma técnica, capacidade ou forma apropriada é adquirida:

```text
uso válido
+
treino
+
desafios
        ↓
      Mastery
```

---

# 29. Funções possíveis da Mastery

**Estado:** `DECIDIDO`

Mastery representa domínio específico.

Ela poderá melhorar, conforme a natureza da capacidade:

- dano;
- efeito;
- defesa;
- eficiência;
- custo;
- velocidade de execução;
- alcance;
- mobilidade;
- estabilidade;
- confiabilidade;
- variantes;
- aplicações avançadas;
- elegibilidade para treinamentos posteriores.

### Dano e Mastery

Mastery poderá aumentar moderadamente o dano de uma técnica ofensiva.

Exemplo:

```text
Potência
→ principal fonte de força bruta

Mastery
→ bônus moderado pelo domínio específico
```

Portanto:

```text
mesma Potência
+
Mastery maior em Cero
=
Cero moderadamente mais eficaz
```

Mastery não deverá transformar-se em um segundo atributo de Potência.

---

# 30. Mastery melhora a função principal

**Estado:** `DECIDIDO`

Nem toda Mastery aumenta dano.

Exemplos:

| Capacidade | Mastery poderá melhorar |
|---|---|
| Cero | dano, eficiência, execução, variantes |
| Shunpo | eficiência, execução, mobilidade |
| Hierro | eficácia defensiva |
| Blut Vene | defesa |
| Kidō ofensivo | dano/efeito e execução |
| Supressão de Reiatsu | capacidade de ocultação |
| Percepção Espiritual | alcance e precisão |

Regra:

> **Mastery melhora moderadamente a eficácia principal daquilo que está sendo treinado.**

---

# 31. M05-03 — Reiryoku

## M05-03A

**Estado:** `DECIDIDO`

Reiryoku não será uma nova barra.

A **Energia Espiritual** do jogo representa o Reiryoku atualmente disponível ao personagem.

```text
Reserva
    ↓
capacidade máxima

Energia Espiritual
    ↓
Reiryoku disponível para gameplay
```

Reserva e Reiryoku não substituem Potência.

Um personagem pode possuir enorme Reserva e ainda ter Potência relativamente baixa.

---

# 32. Reiatsu

## M05-03B

**Estado:** `DECIDIDO`

Reiatsu não é:

- atributo;
- recurso;
- barra;
- Battle Power.

Reiatsu é a **manifestação/pressão exterior do poder espiritual do personagem**.

Ela é derivada da condição espiritual do personagem e pode ser influenciada por:

- Potência;
- Reserva;
- estado;
- poder;
- forma;
- Controle.

Não existe ainda uma fórmula definitiva.

---

# 33. Estados de manifestação da Reiatsu

**Estado:** `DECIDIDO`

Conceitualmente, o personagem pode possuir três estados:

```text
SUPRIMIDA
NATURAL
LIBERADA
```

### Suprimida

O personagem tenta esconder sua assinatura espiritual.

Controle e treinamento específico participam dessa capacidade.

### Natural

Manifestação normal, sem esforço deliberado para esconder ou pressionar.

### Liberada

O personagem exterioriza conscientemente sua pressão espiritual.

---

# 34. Controle e vazamento de Reiatsu

**Estado:** `DECIDIDO`

Um personagem com:

```text
Reserva alta
Controle baixo
```

pode possuir grande poder espiritual, porém dificuldade para esconder sua presença.

Um personagem com:

```text
Reserva alta
Controle alto
```

consegue regular melhor sua emissão.

Controle, portanto, possui importância também fora de dano e consumo de recursos.

---

# 35. Opressão espiritual

> **Recorte básico vigente — M06-11L–Q, aprovado em 20/10/2026:** Liberação deliberada com manutenção, área limitada e opressão de movimento comum apenas sobre adversários elegíveis muito inferiores. Natural não aplica essa opressão; não há dano, paralisia, perda de comandos, penalidade automática à velocidade das técnicas de mobilidade, nem novo consumo de Stamina/stagger presumido. Os efeitos mais amplos listados abaixo são possibilidades anteriores, não concessões da capacidade básica. Exceção futura exige fonte/ficha e decisão no próprio escopo.

**Estado:** `DECIDIDO`

Diferenças muito grandes de poder espiritual podem produzir efeitos reais.

Possíveis efeitos:

- percepção de pressão;
- intimidação;
- dificuldade de movimento;
- interferência em Stamina;
- stagger;
- medo em certas entidades;
- em diferenças extremas, efeitos adicionais.

Entretanto:

> **Opressão espiritual não será uma técnica gratuita de dano em área.**

Contra personagens de capacidade semelhante, liberar Reiatsu não substitui o combate.

O sistema deverá considerar diferença significativa de poder, não diferenças mínimas.

---

# 36. Resistência à pressão espiritual

**Estado:** `DECIDIDO EM PRINCÍPIO`

Não será criado um sexto atributo chamado "Resistência Espiritual".

A capacidade de suportar Reiatsu poderá derivar de elementos já existentes, como:

- poder espiritual próprio;
- Resistência;
- estado;
- capacidades específicas.

A fórmula é `PENDENTE`.

---

# 37. Percepção espiritual básica

**Estado:** `DECIDIDO`

Personagens espiritualmente conscientes possuem alguma percepção básica de presenças muito evidentes.

Essa percepção natural não entrega informações precisas.

Exemplo:

```text
"Há uma presença espiritual poderosa por perto."
```

Ela não fornece automaticamente:

- coordenadas;
- Battle Power;
- atributos;
- identidade.

---

# 38. Skills treináveis de Reiatsu

**Estado:** `DECIDIDO COMO CONTRATO`

Certas capacidades de manipulação espiritual serão skills treináveis.

Três fundamentos são reconhecidos:

### Percepção Espiritual

Permite sentir e interpretar Reiatsu com maior precisão.

Mastery poderá melhorar:

- sensibilidade;
- alcance;
- direção;
- estimativa de distância;
- leitura de intensidade;
- reconhecimento de assinaturas familiares.

### Supressão de Reiatsu

Permite esconder conscientemente a própria presença.

Mastery poderá melhorar:

- qualidade da supressão;
- eficiência;
- capacidade de esconder grandes reservas;
- resistência contra percepção adversária.

### Liberação de Reiatsu

Permite exteriorizar conscientemente a própria pressão.

Mastery poderá melhorar:

- controle da intensidade;
- estabilidade;
- direcionamento;
- eficiência da manifestação.

A skill não cria poder que o personagem não possui.

---

# 39. Refinamentos futuros de percepção

> **Consolidação posterior:** M06-11F/G/H já inclui leitura breve, informação aproximada e reconhecimento de assinatura familiar na mesma Mastery de Percepção, também usada por Pesquisa. Não criar outra técnica/medidor para cada nome abaixo automaticamente. Rastreamento contínuo, pressão focalizada e outros refinamentos não cobertos continuam no conteúdo futuro.

**Estado:** `BACKLOG M06`

Possíveis técnicas futuras:

- Foco Espiritual;
- Rastreamento Espiritual;
- Reconhecimento de Assinatura;
- Pressão Focalizada;
- refinamentos raciais.

O catálogo definitivo pertence ao M06.

---

# 40. Mentores e ensino espiritual

> **Aplicação Fullbringer vigente:** reação de um objeto é fonte possível, não exigência para todo começo. M04/F12 e M06-10 permitem fundamentos e Bringer Light antes do poder/objeto canônico. A fonte deve conhecer o tema; ter NPC não substitui prática nem obriga um professor para cada técnica.

**Estado:** `DECIDIDO COMO CONTRATO`

Nem toda capacidade avançada de Reiatsu será conhecida naturalmente.

NPCs, instituições, registros, instinto ou experiências poderão ensinar capacidades.

Contrato racial:

### Shinigami

Pode aprender através de:

- Academia;
- instrutores;
- veteranos;
- instituições.

### Hollow/Arrancar

Pode aprender através de:

- instinto;
- sobrevivência;
- ambiente;
- Hollow veterano;
- Arrancar experiente.

### Quincy

Pode aprender através de:

- família;
- registros;
- comunidade;
- mentor independente;
- tradição Quincy.

### Fullbringer

Pode começar através:

- da reação do próprio objeto;
- de descoberta intuitiva;
- posteriormente, de outro Fullbringer.

O M05 estabelece que esse aprendizado existe.

O M06 define as skills.

O M08 define NPCs, mestres, relações e disponibilidade concreta de ensino.

---

# 41. Reishi

## M05-03E

**Estado:** `DECIDIDO`

Reishi não é:

- atributo;
- barra universal;
- recurso pessoal adicional.

Reishi é tratado como uma **propriedade espiritual do ambiente**.

Diferentes locais poderão possuir condições espirituais distintas.

---

# 42. Quincy e Reishi

**Estado:** `DECIDIDO`

Quincy possuem interação especial com Reishi ambiental.

```text
Energia Espiritual própria
        +
Reishi ambiental
```

Isso não cria uma segunda barra.

O jogador Quincy não deverá interromper constantemente seu gameplay para coletar partículas manualmente.

O ambiente poderá modificar:

- eficiência;
- regeneração;
- determinadas técnicas;
- disponibilidade espiritual;
- vantagens específicas.

Entretanto:

> **nenhum ambiente deverá impedir completamente um Quincy de utilizar seu sistema básico.**

---

# 43. M05-04 — Battle Power

## M05-04A — Definição

**Estado:** `DECIDIDO`

Battle Power é uma **estimativa numérica derivada da capacidade geral de combate do personagem**.

Ele não é:

- nível;
- atributo;
- Reiatsu;
- recurso;
- requisito universal.

Sua função é fornecer uma leitura resumida de força.

---

# 44. Componentes do Battle Power

**Estado:** `DECIDIDO EM PRINCÍPIO`

Battle Power poderá considerar:

```text
Atributos
+
Mastery relevante
+
capacidades
+
poder principal
+
formas/estados
+
equipamento relevante
```

Os cinco atributos formam sua principal fundação.

A fórmula é `PENDENTE`.

---

# 45. Mastery e Battle Power

**Estado:** `DECIDIDO`

Mastery contribui moderadamente para Battle Power.

Entretanto, o sistema não poderá simplesmente:

```text
somar todas as Masteries
```

Isso recompensaria quantidade acima de qualidade.

A fórmula futura deverá considerar:

- relevância;
- domínio;
- retornos decrescentes;
- repertório efetivamente útil.

Conhecer muitas técnicas pouco treinadas não deve automaticamente superar um personagem extremamente habilidoso em um repertório menor.

---

# 46. Battle Power Base e Atual

**Estado:** `DECIDIDO`

O sistema poderá distinguir:

### Battle Power Base

Capacidade consolidada do personagem sem estados temporários relevantes.

### Battle Power Atual

Capacidade enquanto uma forma ou estado modificador está ativo.

Exemplo conceitual:

```text
Base
12.000 BP

Bankai ativo
↓
Battle Power atual aumenta
```

O M07 determina como cada forma modifica a capacidade real.

---

# 47. Recursos atuais não alteram Battle Power continuamente

**Estado:** `DECIDIDO`

Não devem causar oscilação constante de BP:

- perder Vida;
- gastar Stamina;
- gastar Energia Espiritual.

Battle Power mede capacidade geral, não combustível momentâneo.

Portanto:

```text
Vida 100% → 50%
```

não significa:

```text
Battle Power 20.000 → 10.000
```

---

# 48. Battle Power não decide vencedor

**Estado:** `DECIDIDO`

Battle Power representa vantagem geral, não resultado automático.

Um personagem com BP inferior ainda pode vencer devido a:

- habilidade;
- matchup;
- domínio;
- gerenciamento de recursos;
- cenário;
- estratégia;
- propriedades especiais do poder.

Quanto maior a diferença de BP, maior tende a ser a confiabilidade da estimativa de superioridade.

---

# 49. Battle Power não autoriza conteúdo

**Estado:** `DECIDIDO`

Battle Power não deverá, sozinho:

- liberar técnica;
- liberar transformação;
- conceder patente;
- conceder relacionamento;
- completar quest;
- substituir Mastery;
- substituir vínculo.

Exemplo:

```text
Battle Power alto
≠
Bankai automaticamente disponível
```

---

# 50. Battle Power não é Reiatsu

**Estado:** `DECIDIDO`

```text
Battle Power
=
abstração de interface/game design


Reiatsu
=
fenômeno existente dentro do universo
```

Um personagem pode possuir presença espiritual impressionante e, ainda assim, possuir fraquezas gerais de combate que Battle Power considera.

---

# 51. Visualização do Battle Power

**Estado:** `DECIDIDO`

O jogador pode visualizar **seu próprio Battle Power exato**.

O Battle Power de outras entidades não deverá aparecer automaticamente como número preciso.

A avaliação de adversários deverá conversar com:

- Percepção Espiritual;
- Reiatsu;
- Supressão.

Exemplos:

```text
"Presença muito superior."

"Poder aproximadamente equivalente."

"Presença inferior à sua."
```

Supressão poderá dificultar ou enganar essa avaliação.

---

# 52. Transformações e Battle Power

**Estado:** `DECIDIDO`

Não existe multiplicador universal obrigatório.

Não será presumido:

```text
Shikai = ×1,5
Bankai = ×3
Resurrección = ×3
Vollständig = ×3
```

Cada forma poderá modificar capacidades de maneira própria.

Battle Power deverá refletir o resultado dessas mudanças.

O M07 define as transformações.

---

# 53. Resumo da arquitetura

```text
                        PERSONAGEM

        ┌──────────────────┼──────────────────┐
        │                  │                  │
    ATRIBUTOS          RECURSOS           TÉCNICAS
        │                  │                  │
 Potência             Vida               Mastery
 Vitalidade           Stamina
 Resistência          Energia
 Reserva
 Controle
        │                  │                  │
        └──────────────────┼──────────────────┘
                           ↓
                    CAPACIDADE REAL
                           ↓
                     BATTLE POWER
```

Paralelamente:

```text
Reiryoku
→ Energia Espiritual disponível

Reiatsu
→ manifestação do poder

Reishi
→ matéria/propriedade espiritual do ambiente
```

---

# 54. Resumo da progressão

```text
ATRIBUTOS
→ Spiritual Points
+ prática válida secundária


TÉCNICAS
→ aquisição/aprendizado apropriado
→ treinamento
→ Mastery


PODERES / FORMAS
→ requisitos próprios
→ narrativa/provas quando apropriado
→ Mastery quando aplicável


BATTLE POWER
→ apenas resume o resultado
```

---

# 55. Revisões formais sobre o Módulo 02

As decisões deste módulo refinam e substituem partes do modelo anterior de `02-trilhas-de-progressao.md`.

Essas revisões devem ser registradas para impedir contradições documentais.

---

## REV-M02-01 — Rank e XP prática separados nos atributos

**Modelo anterior:**  
Atributos possuíam Rank comprado e experiência prática como registros separados.

**Modelo atual:** `SUPERADO`

Agora existe:

```text
um valor de atributo
+
um único progresso para o próximo ponto
```

Spiritual Points e prática alimentam esse mesmo progresso.

---

## REV-M02-02 — Ranks comprados de disciplinas/técnicas

**Modelo anterior:**  
Disciplinas e técnicas poderiam possuir ranks comprados com Points + experiência prática.

**Modelo atual:** `SUPERADO`

Técnicas passam a utilizar:

```text
aquisição/desbloqueio apropriado
        ↓
Mastery
```

Não haverá um segundo rank comprado com Spiritual Points apenas para representar proficiência técnica.

---

## REV-M02-03 — Spiritual Points e Mastery

**Estado:** `REAFIRMADO`

Spiritual Points **não compram Mastery**.

Mastery é conquistada através de:

- prática;
- uso;
- treinamento;
- desafios apropriados.

---

## REV-M02-04 — Spiritual Points como moeda de técnicas

> **Qualificação posterior — REV-SP-01, 22/10/2026:** a moeda de compras permanece estrutural e não está genericamente limitada a atributos. A formulação abaixo é anterior à correção direta do usuário; não deve eliminar compras de técnicas/habilidades compatíveis. Aplicar a seção 11.1. Mastery continua não comprável e não há taxa automática para todo conteúdo.

**Modelo anterior:**  
Pontos poderiam comprar ou melhorar disciplinas e técnicas.

**Modelo atual:** `REVISADO`

No modelo atual, Spiritual Points têm como função principal direta o desenvolvimento dos **atributos fundamentais**.

Técnicas seguem seu sistema próprio de:

- acesso;
- aprendizado;
- aquisição;
- Mastery.

Caso algum conteúdo futuro exija custo especial, ele deverá ser justificado explicitamente pelo módulo responsável e não será presumido pela existência dos Spiritual Points.

---

## REV-M02-05 — Pontos como requisito obrigatório de grande poder

> **Qualificação vigente — REV-SP-02/M05-11.2:** o usuário explicitou compra de skills e transformações. Os requisitos próprios abaixo abrem/condicionam a aquisição, sem eliminar seu componente de compra. A compra/desbloqueio usa SP; ativação/manutenção usa os recursos definidos na ficha. A formulação antiga abaixo não exclui compras de formas.

**Modelo anterior:**  
Grandes marcos poderiam presumir um componente de investimento em Points.

**Modelo atual:** `REVISADO`

Transformações e grandes poderes deverão utilizar requisitos próprios definidos pelo M07.

Podem envolver:

- Jornada;
- vínculo;
- prova;
- Mastery;
- condição racial;
- aprendizado;
- outros marcos apropriados.

Spiritual Points não serão presumidos automaticamente como requisito obrigatório apenas porque o poder é avançado.

---

# 56. Responsabilidades enviadas aos próximos módulos

## M06 — Habilidades e Combate

Deverá definir:

- categorias de habilidade;
- ataques básicos;
- técnicas ativas;
- técnicas passivas;
- Zanjutsu;
- Hakuda;
- Hohō;
- Kidō;
- técnicas Hollow;
- técnicas Quincy;
- técnicas Fullbringer;
- aquisição;
- execução;
- custo individual;
- cooldown;
- interação de atributos;
- Mastery específica;
- skills de Reiatsu;
- defesa;
- esquiva;
- combos;
- combate.

---

## M07 — Transformações e Domínio

Deverá definir:

- Shikai;
- Bankai;
- evoluções Hollow;
- Resurrección;
- Vollständig;
- desenvolvimento do Fullbring;
- ativação;
- manutenção;
- reversão;
- custos;
- Mastery de formas;
- requisitos;
- impacto em atributos e Battle Power.

---

## M08 — NPCs, Mentores e Facções

Deverá definir:

- quem ensina;
- onde ensina;
- requisitos de acesso ao mentor;
- relações;
- reputação;
- instituições;
- serviços;
- treinamentos especiais.

---

## M09 — Mobs, Bosses e Encontros

Deverá fornecer:

- ameaças válidas para treinamento;
- escala de dificuldade;
- encontros que evitem farm trivial;
- condições relevantes para prática de atributos e Mastery.

---

## M11 — Itens e Economia

Deverá definir:

- itens de recuperação;
- consumíveis;
- equipamentos;
- impacto material;
- relação entre economia e recursos.

---

## M15 — Multiplayer e Balanceamento

Deverá validar:

- PvP;
- progressão em party;
- diferenças de Battle Power;
- catch-up;
- escala de atributos;
- Reiatsu entre jogadores;
- Supressão vs. Percepção;
- balanceamento racial.

---

# 57. Pendente — calibração numérica

O módulo está conceitualmente especificado, mas os seguintes números **não estão decididos**:

- valores iniciais de atributos;
- diferenças raciais iniciais;
- fórmula de custo 1 → 10.000;
- quantidade de Spiritual Points recebida;
- contribuição exata da prática;
- quantidade de XP por ação;
- curva de Potência → dano;
- curva de Vitalidade → Vida;
- curva de Resistência → Stamina;
- curva de Resistência → mitigação;
- curva de Reserva → Energia;
- curva de Controle → eficiência;
- regeneração de Vida;
- regeneração de Stamina;
- regeneração de Energia;
- duração do estado de combate;
- efeitos numéricos da Exaustão;
- contribuição da Mastery para dano/efeito;
- custo das técnicas;
- fórmula de Battle Power;
- impacto numérico das formas;
- thresholds de Opressão Espiritual;
- alcance e precisão de Percepção;
- influência numérica do Reishi ambiental.

Esses valores deverão ser definidos através de:

```text
M06
+
M07
+
protótipo
+
simulação
+
playtest
+
balanceamento
```

Não devem ser escolhidos arbitrariamente antes desses sistemas existirem.

---

# 58. Riscos conhecidos para balanceamento

## Resistência

É o atributo de maior risco porque concede:

- Stamina;
- mitigação de dano.

Deverá possuir curvas cuidadosamente controladas.

---

## Controle

Não deverá reduzir custos até permitir técnicas praticamente gratuitas.

---

## Mastery

Não deverá aumentar dano de forma tão grande que substitua Potência.

---

## Progressão prática

Não poderá ser farmada de maneira trivial ou automatizada.

---

## Atributos máximos

10.000 representa teto de progressão, não multiplicador direto de poder.

---

## Battle Power

Não poderá tornar-se requisito universal nem determinar automaticamente vencedores.

---

## Reiatsu

Não poderá virar aura passiva capaz de eliminar automaticamente conteúdo relevante.

---

# 59. Critério de conclusão do módulo

O Módulo 05 é considerado:

# `ESPECIFICADO CONCEITUALMENTE`

Porque já define:

- cinco atributos universais;
- responsabilidades de cada atributo;
- escala 1–10.000;
- progressão integrada;
- Spiritual Points;
- prática;
- custo crescente;
- anti-exploit;
- Vida;
- Stamina;
- Energia Espiritual;
- regeneração conceitual;
- estado de combate;
- esgotamento;
- custos universais;
- diferenças raciais;
- Reiryoku;
- Reiatsu;
- Reishi;
- percepção;
- supressão;
- liberação;
- opressão;
- relação com mentores;
- contrato de Mastery;
- Battle Power;
- relação com módulos posteriores.

As fórmulas e valores numéricos permanecem deliberadamente abertos.

---

# 60. Contrato final do M05

A arquitetura central pode ser resumida como:

```text
5 ATRIBUTOS UNIVERSAIS
Potência
Vitalidade
Resistência
Reserva
Controle

        ↓

3 RECURSOS UNIVERSAIS
Vida
Stamina
Energia Espiritual

        ↓

ATRIBUTOS
Spiritual Points + prática válida

SKILLS E TRANSFORMAÇÕES — REV-SP-02
requisitos/contexto → compra de aquisição com Spiritual Points
uso → Energia/Stamina conforme a ficha
domínio → prática/Mastery, sem compra

        ↓

REIRYOKU
Energia espiritual disponível

REIATSU
manifestação do poder

REISHI
propriedade espiritual ambiental

        ↓

BATTLE POWER
resumo informativo da capacidade de combate
```

E o princípio central de progressão permanece:

> **O jogador não escolhe permanentemente aquilo em que será bom. Ele escolhe aquilo em que ficará bom primeiro.**

Um personagem dedicado pode desenvolver todos os seus atributos e dominar todo o repertório legitimamente acessível ao seu caminho, enquanto narrativa, raça, poder principal, aprendizado, vínculo e transformações continuam preservando a identidade de sua jornada.
