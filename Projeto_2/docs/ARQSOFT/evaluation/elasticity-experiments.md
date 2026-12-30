# Experiência de elasticidade (`EXP-ELAST-01`): interpretação arquitetural

> **Issue:** [`#55`](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/55) (`ISSUE-26`) · **Autor:** Gonçalo Neto (`1260529`) · **Critério:** ARQSOFT `2.4` (`ASR-ELAST`)
> **Desenho:** [experimental-evaluation-design](experimental-evaluation-design.md) · **Decisão avaliada:** `TM-07` ([Iteração 3](../system-to-be/ADD/add-iteracao-3-elast-messaging-saga.md))

Os dados são os da campanha `C-ELAST` de ODSOFT, com a mesma autoria. O método, os números por repetição e os limites estão em [elasticity-campaign](../../ODSOFT/measurement/elasticity-campaign.md), e os dados brutos em [`campaigns/elasticity/results/`](../../../campaigns/elasticity/results/20261230-151840_c-elast/campaign-summary.md). Este documento diz o que os resultados mudam na decisão.

## 1. Resposta à pergunta do desenho experimental

> *Qual o ganho marginal e o overhead de infraestrutura ao escalar e libertar réplicas?*

**Neste ambiente, o ganho foi negativo e o custo mediu-se.** Valores das duas repetições (r1 · r2):

| | Fixa (2 réplicas) | Elástica (2 → 4 → 2) |
|---|---:|---:|
| `p95` na 2.ª metade do pico (ms) | 130 · 11 523 | 7 364 · 30 057 |
| Pedidos com erro | 0 · 18 | 37 · 339 |
| Réplica·segundo do `lms-authnusers` | 840 · 839 | 1 333 · 1 360 (+59 % · +62 %) |
| Tempo com réplicas novas saudáveis dentro do pico | — | 34 s · 33 s, de 180 |

- **O que isto diz:** acrescentar réplicas a um *host* sem CPU livre não acrescenta capacidade; gasta-a a arrancar.
- **O que não diz:** que 4 réplicas quentes, com CPU para as alimentar, sirvam pior do que 2. O pico acabou antes de isso se poder ver.
- **Reserva:** a máquina estava mais lenta na r2, sem causa identificada. O sentido repetiu-se, mas a dimensão da diferença não é conclusiva.

**Overhead de infraestrutura** (Traefik, RabbitMQ, MongoDB e as 4 bases de dados PostgreSQL):

| | A 20 pedidos/s | A 180, fixa | A 180, elástica |
|---|---:|---:|---:|
| Memória (MiB) | 621–743 | 682–756 | 745–759 |
| CPU (100 % = 1 núcleo) | 24–53 % | 73–85 % | 97–124 % |

- **É um custo fixo em memória:** cerca de 0,7 GB dos 4,3 GB do sistema, haja ou não procura. Escalar um serviço não o aumenta; já cada réplica acrescenta cerca de 420 MiB.
- **Não encolhe.** A elasticidade só atua sobre os serviços sem estado. Com 2 réplicas em todo o lado, o sistema parado continua a ocupar mais de 4 GB, e é aí que está a maior parte do custo.

## 2. As táticas do `TM-07`, uma a uma

| Tática | Resultado | Porquê |
|---|---|---|
| Escalar só o serviço que é o gargalo | **Confirmada** | A política escolheu o `lms-authnusers` nas duas repetições. No P1, seria preciso replicar o monólito inteiro para dar CPU ao *login* |
| Serviços sem estado, réplicas intercambiáveis | **Confirmada** | As réplicas entraram e saíram sem coordenação; 0 erros causados pela retirada |
| Reagir à saturação, e não ao número de pedidos | **Confirmada** | A 60 pedidos/s, acima de `Y`, 0 mudanças: não gastou o que não era preciso |
| Histerese (limiares diferentes, amostras seguidas, `cooldown`) | **Confirmada**, com custo | 0 oscilações, mas é responsável por 44 a 53 s da subida |
| Escala reativa para absorver um pico | **Refutada** neste ambiente | Demora 146 s a reagir; só serve para picos bem mais longos do que isso |

## 3. Revisão das hipóteses

| Cenário | Hipótese | Resultado |
|---|---|---|
| `QA-ELAST-01` | Réplicas saudáveis ≤ 60 s, erros < 1 % | **Refutada:** 145 s · 146 s. Só o arranque são 92 a 103 s |
| `QA-ELAST-02` | De volta a 2 em ≤ 120 s, recursos libertados | **Refutada no tempo** por pouco (124 s · 132 s); **confirmada** na libertação |
| `QA-ELAST-03` | 0 mudanças numa procura que as réplicas servem | **Confirmada** |

## 4. O que muda no desenho

1. **O limite do `TM-07` é o tempo de arranque, e não a política.** Mesmo a decidir no instante zero, os 60 s falhariam. Cumpri-los exige uma réplica já pronta ou um arranque muito mais curto (CDS, imagem nativa); afinar limiares não chega.
2. **A elasticidade precisa de folga onde vai crescer.** Com um só nó, a política deve verificar se há CPU livre antes de escalar. Sem folga, limitar os pedidos aceites (*load shedding*) protege melhor o serviço do que mais réplicas.
3. **O gargalo é CPU de um cálculo propositadamente caro.** O bcrypt não se resolve com *cache* nem com BD. Baixar o seu custo poupava CPU à custa da segurança; preferimos pagar em réplicas ou limitar *logins* simultâneos.
4. **O *login* esgota as ligações à BD antes de recusar pedidos.** Cada espera dura 30 s. O arquiteto deve decidir quanto esperar, como já se fez no *gateway* depois da [`#56`](availability-experiments.md): um limite curto transforma uma fila de 30 s numa recusa imediata.
5. **O isolamento entre serviços é lógico, e não físico.** Num só *host*, escalar o *login* fez subir o `p95` de ler um livro de 23 para 331 ms na 2.ª metade do pico (r1). Limites de CPU por contentor não chegam se a soma exceder a máquina: é preciso reservar CPU ou ter mais nós.

**Mantém-se o `TM-07`.** A decisão de escalar por serviço está certa e a escolha do gargalo funcionou. O que se revê é a expectativa: serve para subidas de procura de vários minutos em máquinas com folga, e não para picos curtos. Como os picos previstos são raros, a configuração fixa de 2 réplicas chegou até aos 160 pedidos/s na escada, quatro vezes o `Y` assumido. Esse limite desce quando a máquina está mais lenta: na `#57`, 140 já foram demais.

## 5. Transita para a revisão (`#58`)

Respondido na [revisão das decisões](add-review.md#21-tm-07--escala-horizontal-por-serviço), salvo a repetição da medida:

- Réplica pronta ou arranque mais curto, comparando o custo em memória com o tempo ganho.
- Condição de CPU livre na política (`#57`). A contagem das amostras durante o `cooldown` já está feita, e falta medi-la.
- Repetir com vários nós ou com o k6 noutra máquina (`#45`), para medir o ganho com as réplicas quentes.
