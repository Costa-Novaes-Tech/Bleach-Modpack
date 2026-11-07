# Proposta Documental — Fatia P1/P2: Primeira Aquisição de Skill com SP e Mentoria Piloto

**Data:** 06/11/2026  
**Frente:** Antigravity B — Preparação de lore e progressão P1/P2  
**Referência de Design:** M05/REV-SP-02 (Modelo Dragon Mine Z: SP compra skills/formas; Mastery desenvolve por prática), M08 e M13  
**Status:** `PROPOSTA DOCUMENTAL TÉCNICA` (Somente planejamento, nenhum mentor novo ou regra de preço implementados nesta rodada)

---

## 1. Objetivo da Fatia Piloto P1/P2

A integração da missão inicial da Rukia (`MAIN-SUB-01`) estabeleceu o fluxo narrativo mínimo para o Shinigami: obtenção da Asauchi e liberação de `MAIN-SUB-02`. No entanto, o personagem ainda carece do ciclo canônico de progressão:
- **P1:** Primeira aquisição autoritativa de uma **habilidade de fundamento** paga com Spiritual Points (SP).
- **P2:** Mentor piloto contextualizado da Academia de Shinigamis que oferece a instrução, exige requisitos e instrui a prática.

Esta proposta delimita a arquitetura dessa fatia para implementação futura limpa, mantendo conformidade estrita com o contrato `REV-SP-02`.

---

## 2. Arquitetura Técnica da Fatia Piloto

```
[Jogador com Asauchi & SP acumulado]
                   │
                   ▼
[Interação com Instrutor da Academia (P2)]
 • Localização: Karakura / Campo de Treinamento
 • Validação de Contexto: Raça = Shinigami, MAIN-SUB-01 concluída
                   │
                   ▼
[Interface do Mentor / Journal (UI)]
 • Exibe descrição da habilidade, pré-requisitos e custo em SP
 • Sem nível global de personagem (invariante fundamental)
                   │
                   ▼ (Confirmação de Compra pelo Jogador)
[Validação e Débito Autoritativo no Servidor (P1)]
 • Servidor valida saldo de SP (trainingPoints) e pré-requisitos
 • Debita SP uma única vez (ProgressionService.purchaseSkill)
 • Registra skill nível 1 em SkillsData (NBT persistente schema 9)
 • Dispara sincronização cliente (SyncHelper.full)
                   │
                   ▼
[Desenvolvimento de Mastery por Prática Válida]
 • Mastery NÃO PODE SER COMPRADA com SP ou moedas (REV-SP-02)
 • Execução de golpes/exercícios válidos reporta ganho ao servidor
 • Mastery cresce gradualmente de 0% a 100% via MasteryPracticeService
 • Desbloqueia novas variantes ou reduções de custo pelo uso
```

---

## 3. Componentes da Fatia

### 3.1 Fonte Contextual (Mentor Piloto)
- **Candidato:** **Instrutor da Academia de Shinigamis** (Shinigami Instrutor em Karakura ou no Dojo inicial).
- **Papel:** Oferece exclusivamente habilidades fundamentais e orientações de combate básico.
- **Isolamento:** **Rukia NÃO deve se tornar uma mentora universal de compras.** Rukia é o vetor narrativo da campanha do Substituto, enquanto instrutores da Academia representam a formação técnica formal.

### 3.2 Habilidade de Fundamento Candidata
Duas candidatas principais para a primeira aquisição:
1. `zanjutsu_fundamento`: Postura e disciplina com a Asauchi (desbloqueia técnicas básicas de corte ou melhora o recovery de stamina em ataques leves).
2. `reiatsu_controle_basico`: Controle de fluxo espiritual (reduz consumo residual de Reiatsu ou estabiliza o pulso espiritual).

### 3.3 Persistência e Idempotência
- A aquisição é gravada em `SkillsData` sob a chave da habilidade (`skills.put(id, level)`).
- Persiste no NBT `PlayerData` e sobrevive a relog, mortes (`PlayerEvent.Clone`) e transições dimensionais.
- A compra é autoritativa: uma vez adquirida, o servidor rejeita débitos duplicados para o mesmo nível.

---

## 4. Decisões de Produto Pendentes (Checklist para a Equipe)

Para que a implementação de P1/P2 seja iniciada sem arbitrariedades ou números fictícios, as seguintes decisões técnicas e de design devem ser formalmente alinhadas pela equipe:

### Decisão 1: Conversão dos Ranks Legados vs. Atributos M05
- **Situação Atual:**
  - O código (`AttributeData.java`) possui 7 ranks legados: `zanjutsu`, `hakuda`, `vitality`, `resistance`, `kidou`, `reserve`, `control`.
  - O GDD M05 aprovado define 5 atributos universais: Força, Agilidade, Vitalidade, Reiatsu, Espírito.
- **Pendente:** Decidir se haverá migração formal para os 5 atributos universais no schema 10 ou se os 7 ranks serão mantidos como especializações de perícias (ranks de prática).

### Decisão 2: Definição da Primeira Habilidade
- **Pendente:** Escolha formal entre `zanjutsu_fundamento` ou `reiatsu_controle_basico` como primeira habilidade comprável.

### Decisão 3: Tabela de Preços e Economia de SP
- **Pendente:** Definir a quantidade exata de SP necessária para comprar a primeira skill e a fórmula de escalonamento para níveis subsequentes (sem inventar custos nesta fase).

### Decisão 4: Fontes Canônicas de Obtenção de SP
- **Pendente:** Estabelecer como o jogador ganha SP:
  - Recompensas de conclusão de missões da campanha principal (ex: MAIN-SUB-02 em diante);
  - Exercícios e treinos no Dojo/Academia;
  - Eliminação de ameaças de nível compatível.
  - *Regra inegociável:* Não converter XP vanilla em SP.

### Decisão 5: Tratamento de Recompensas de Protótipo e DevKit
- **Pendente:** Aposentar definitivamente a classe `TransformationReward` e substituir comandos de devkit por concessões de teste que respeitem os contratos modulares de Zanpakuto (Asauchi -> Shikai -> Bankai por linhagem específica).
