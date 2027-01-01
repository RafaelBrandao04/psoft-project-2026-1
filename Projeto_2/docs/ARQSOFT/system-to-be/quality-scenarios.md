# Requisitos do *Product Owner* e cenários de qualidade

**Autor:** Gonçalo Neto, com Rafael Brandão (`ASR-PERF`, `ASR-API-LED`) e Daniel Silva (`ASR-AVAIL`, `ASR-COMPAT`) · **Issue:** [`#31`](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/31) (`ISSUE-02`) · **Critério:** ARQSOFT `1.1` · **Data:** 30/12/2026, revisto a 01/01/2027

O [`C2`](../../enunciado/C2%20Architecturally%20Significant%20Requirements.pdf) pede que os cenários sejam obtidos junto do PO, e que se distingam expectativas de negócio, condições experimentais e escolhas de implementação. **Não há respostas do PO registadas.** Os valores deste documento são, por isso, **pressupostos do grupo**, com a razão de cada um. A secção 1 diz o que muda se o PO responder outra coisa.

As condições dos ensaios estão nos [cenários de avaliação operacional](../../ODSOFT/measurement/evaluation-scenarios.md) (ODSOFT).

## 1. Perguntas ao PO

| # | Pergunta | Pressuposto enquanto não há resposta | Se a resposta for outra |
|---|---|---|---|
| Q1 | Quantos pedidos por período são "procura elevada" (`Y`)? | P1: `Y` = 40 pedidos/s | Mudam as taxas das campanhas e a política de escala |
| Q2 | Com que frequência há picos, e quanto duram? | P2: raros, em inícios de semestre e épocas de exames; pelo menos 15 min | Se durarem poucos minutos, escalar deixa de compensar |
| Q3 | Que tempo de resposta é aceitável? | P3: p95 ≤ 300 ms e p99 ≤ 600 ms, no servidor | Muda o critério de aprovação em *staging* |
| Q4 | Que taxa de erros é tolerável? | P4: < 1 % em carga e numa falha; 0 numa atualização bem-sucedida | Mudam os critérios de carga e disponibilidade |
| Q5 | Os 25 % são de débito ou de tempo de resposta? Face a quê? | P5: um dos dois, face ao monólito do P1 no mesmo *hardware* | Muda só a conclusão, não a medição |
| Q6 | Que falhas o sistema tem de suportar, e durante quanto tempo? | P6: uma réplica, o RabbitMQ até 60 s ou o MongoDB do catálogo | Falhas maiores exigem mais do que um servidor |
| Q7 | Quanto pode demorar uma alteração a aparecer nas consultas? | P7: 1 s em carga normal, 5 s em pico | Um valor próximo de zero põe em causa o CQRS (`TM-01`) |
| Q8 | Que alterações da API são "casos extremos"? | P8: nenhuma foi necessária; as rotas do P1 mantêm-se | Podia simplificar-se a API |
| Q9 | Quem responde por cada requisito funcional? O enunciado repete "Student A" | P9: o segundo é do "Student B" | Só muda a autoria |
| Q10 | Qual é o "serviço A" e qual é o "serviço B"? | P10: A = `lms-books`, automático; B = `lms-authnusers`, com aprovação | Trocam os dois *pipelines* de promoção |
| Q11 | Como se desbloqueia um leitor depois de resolvida a perda, e o exemplar é cobrado? | P11: fora do âmbito; o bloqueio mantém-se | Falta uma operação nova no `lms-readers` |
| Q12 | Os dados de um leitor com filiação encerrada podem ser apagados? | P12: não; o enunciado pede que o histórico se mantenha | Muda a RF2 |
| Q13 | Num pico, quanto tempo pode o sistema demorar a ter mais capacidade, e a libertá-la depois? | 60 s para acrescentar réplicas e 120 s para as retirar (`QA-ELAST-01` e `02`) | Muda o critério, não a medição. A [revisão da ADD](../evaluation/add-review.md) propõe 180 s para acrescentar |
| Q14 | Num A/B, que diferença de conversão justifica mudar para a variante nova? | 15 pontos percentuais ([`#53`](../../ODSOFT/rollout-release/ab-testing.md)) | Muda o tamanho da amostra. A regra de hoje só exige que B seja melhor, não que o seja em 15 pontos |
| Q15 | A ordem de prioridades da secção 3 está certa? | Desempenho, disponibilidade, compatibilidade e API-led primeiro; elasticidade depois | Muda a secção 3 e a ordem de resolução dos conflitos |

**Q10.** O enunciado de ODSOFT só fala no serviço A e diz que é ele que pede aprovação. A grelha de avaliação chama A ao serviço automático (critério `3.1`) e B ao que pede aprovação (critério `3.2`), e o grupo segue a grelha. Os dois comportamentos existem; o que está por confirmar é só o nome.

## 2. Pressupostos de negócio

| # | Pressuposto | Razão |
|---|---|---|
| P1 | `Y` = 40 pedidos/s; carga normal = 20 pedidos/s | Corresponde a uma instituição com 10 000 leitores, 5 % ativos ao mesmo tempo no pico, cada um com um pedido a cada 12,5 s: 500 ÷ 12,5 = 40. A carga normal é metade |
| P2 | Picos raros, de pelo menos 15 min; 90 % de consultas | Numa biblioteca consulta-se muito mais do que se altera. A duração justifica escalar: arrancar uma réplica demora cerca de 1 min |
| P3 | p95 ≤ 300 ms, p99 ≤ 600 ms | Uma espera até 1 s não interrompe quem usa a aplicação. O resto fica para a rede e para o ecrã |
| P4 | Erros < 1 %; 0 numa atualização bem-sucedida | Uma falha é inesperada e quem a sofre pode repetir. Uma atualização é planeada, e o enunciado pede que não haja interrupção |
| P5 | Débito ≥ 1,25 × P1 **ou** p95 ≤ 0,75 × P1 | "Desempenho" cobre os dois. O [`C1`](../../enunciado/C1%20Objectives%20and%20responsibilities.pdf) diz que os 25 % não são uma nota mínima: um valor inferior é aceite se for medido e explicado |
| P6 | Falhas de um componente de cada vez, com duração limitada | O `C2` não pede disponibilidade incondicional, e há um só servidor: se ele falhar, pára tudo |
| P7 | Propagação p95 ≤ 1 s (normal) e ≤ 5 s (pico) | Um livro novo não precisa de aparecer no mesmo instante. As regras que não toleram atraso, como não emprestar o mesmo exemplar duas vezes, são verificadas no serviço que tem os dados |

**De onde vêm os números.** Os valores de P1, P3 e P4 estão no [protocolo de medição](../../ODSOFT/measurement/measurement-protocol.md) desde 26/12/2026, antes de qualquer campanha de carga. A conta de P1 foi feita depois e mostra a que instituição correspondem; não os prova. Os resultados preliminares não serviram para ajustar nenhum limite.

## 3. Prioridades

| ASR | Negócio | Dificuldade | Porquê |
|---|---|---|---|
| `ASR-PERF` | Alta | Alta | É o único com um objetivo numérico no enunciado |
| `ASR-AVAIL` | Alta | Média | Sem serviço não há empréstimos; a redundância é uma técnica conhecida |
| `ASR-COMPAT` | Alta | Média | Quebrar clientes tem custo imediato; os contratos detetam-no cedo |
| `ASR-API-LED` | Alta | Média | É uma restrição da organização, não uma escolha |
| `ASR-ELAST` | Média | Alta | Poupa recursos, mas os picos são raros e o sistema funciona sem ela |

**Conflitos entre eles**

| Conflito | Como se resolve |
|---|---|
| `ASR-ELAST` quer menos réplicas; `ASR-AVAIL` quer redundância | Nunca menos de 2 réplicas por serviço em *staging* e produção, mesmo sem procura |
| `ASR-PERF` com CQRS atrasa a leitura; o utilizador espera ver o que alterou | Limite de propagação (P7), só no catálogo |
| `ASR-API-LED` e os vários serviços gastam mais memória do que o monólito | Aceite e medido: faz parte da comparação com o P1 |

## 4. Cenários de elasticidade (`ASR-ELAST`)

| ID | Fonte | Estímulo | Artefacto | Ambiente | Resposta | Medida |
|---|---|---|---|---|---|---|
| **QA-ELAST-01** | Leitores e bibliotecários | A procura sobe e ultrapassa a capacidade das réplicas em execução | Serviços sem estado (`lms-*`) | *Staging*, 2 réplicas, servidor com folga de CPU | O sistema acrescenta réplicas ao serviço que é o gargalo, sem parar as existentes | Réplicas novas saudáveis ≤ 60 s depois de ultrapassado o limiar; erros < 1 % |
| **QA-ELAST-02** | Leitores e bibliotecários | A procura volta ao normal | Os mesmos serviços | *Staging*, réplicas acima do mínimo | O sistema retira as réplicas a mais, deixando acabar os pedidos em curso | De volta a 2 réplicas ≤ 120 s depois da descida; CPU e memória dessas réplicas libertadas; 0 erros causados pela retirada |
| **QA-ELAST-03** | Leitores e bibliotecários | Uma procura que as réplicas existentes conseguem servir, mesmo acima de `Y` | Política de escala | *Staging*, 2 réplicas | O sistema não acrescenta réplicas | 0 mudanças de escala; no ciclo completo, no máximo uma subida e uma descida por serviço |

- **O QA-ELAST-03 é a parte "parcimoniosa" do requisito.** Reagir a `Y` por si só gastaria recursos sem necessidade. A escala reage à saturação (tempo de resposta, CPU, erros), e não ao número de pedidos.
- **Os 60 s não foram cumpridos.** Na [`#55`](../evaluation/elasticity-experiments.md) a subida demorou 109 a 200 s em três repetições, dos quais 66 a 161 s só de arranque. O valor mantém-se: mudá-lo para caber no resultado tirava-lhe o sentido. O documento explica porquê e o que o faria cumprir.
- **Os 120 s só foram cumpridos numa das três repetições** (89 · 164 · 131 s). A política espera 120 s depois de as réplicas novas ficarem prontas antes de as poder retirar. É o preço de evitar que o sistema suba e desça sem parar.

## 5. Todos os cenários

| ASR | Cenários | Especificação | Avaliação |
|---|---|---|---|
| `ASR-PERF` | `QA-PERF-01..03` | [Iteração 1](ADD/add-iteracao-1-perf-apiled.md#2-drivers-e-cenários-de-qualidade-asr-perf-e-asr-api-led) | `EXP-PERF-01` (`#54`) |
| `ASR-API-LED` | `QA-API-01..03` | [Iteração 1](ADD/add-iteracao-1-perf-apiled.md#2-drivers-e-cenários-de-qualidade-asr-perf-e-asr-api-led) | [Coleção Postman do P1](../../../campaigns/compatibility/results/20261230-192520_p1-collection/summary.md) nos dois sistemas; inspeção das rotas e das Sagas |
| `ASR-AVAIL` | `QA-AVAIL-01..04` | [Iteração 2](ADD/add-iteracao-2-avail-compat.md#2-drivers-arquiteturais-e-cenários-de-qualidade-asr-avail-e-asr-compat) | `EXP-AVAIL-01..03` (`#56`) |
| `ASR-COMPAT` | `QA-COMPAT-01..02` | [Iteração 2](ADD/add-iteracao-2-avail-compat.md#2-drivers-arquiteturais-e-cenários-de-qualidade-asr-avail-e-asr-compat) | `EXP-COMPAT-01` (`#41`) |
| `ASR-ELAST` | `QA-ELAST-01..03` | Secção 4 | `EXP-ELAST-01` (`#55`) |

**Alteração ao `QA-AVAIL-04`.** O limite de 15 s para reconstruir o catálogo passa a valer para o catálogo de referência (10 livros). O tempo cresce com o número de livros, como mostrou a [`#56`](../evaluation/availability-experiments.md): acima disso, regista-se o tempo e o tamanho, sem aprovar nem reprovar. É a única condição alterada depois de haver resultados. As execuções já feitas mantêm a classificação que tinham.

## 6. Registo das respostas

| Perguntas | Enviadas | Resposta | O que mudou |
|---|---|---|---|
| Q1 a Q15 | Por enviar | — | — |

**Como se regista.** Cada resposta fica com a data, quem respondeu e por que meio. O valor passa de pressuposto a expectativa confirmada na secção 2, e a diferença para o que foi medido fica escrita.

**Se chegar depois das campanhas,** os resultados oficiais não se alteram: compara-se o que já foi medido com o valor novo e diz-se o que passaria a cumprir ou a falhar. Repetir uma campanha só faz sentido se mudarem as condições do ensaio, e pede uma nova versão do protocolo.

**Se não chegar até à entrega** (03/01/2027), os valores ficam como pressupostos do grupo.

## 7. O que falta

- Enviar as perguntas ao PO e registar as respostas na secção 6.
- A revisão do Rafael e do Daniel fez-se pelo acompanhamento dos *commits*. O protocolo está congelado desde 30/12/2026 (`v1.0-frozen`, `#47`).
