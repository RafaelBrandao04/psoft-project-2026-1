# Experiência de elasticidade (`EXP-ELAST-01`): interpretação arquitetural

> **Issue:** [`#55`](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/55) (`ISSUE-26`) · **Autor:** Gonçalo Neto (`1260529`) · **Critério:** ARQSOFT `2.4` (`ASR-ELAST`)
> **Desenho:** [experimental-evaluation-design](experimental-evaluation-design.md) · **Decisão avaliada:** `TM-07` ([Iteração 3](../system-to-be/ADD/add-iteracao-3-elast-messaging-saga.md))

Os dados são os da campanha oficial `C-ELAST` de ODSOFT (`2026-12-31`, protocolo `v1.0-frozen`, 3 repetições), com a mesma autoria. O método, os números por repetição e os limites estão em [elasticity-campaign](../../ODSOFT/measurement/elasticity-campaign.md), e os dados brutos em [`campaigns/elasticity/results/`](../../../campaigns/elasticity/results/20261231-103713_c-elast/campaign-summary.md). Este documento diz o que os resultados mudam na decisão.

## 1. Resposta à pergunta do desenho experimental

> *Qual o ganho marginal e o overhead de infraestrutura ao escalar e libertar réplicas?*

**Neste ambiente, o saldo durante o pico foi negativo, e o custo mediu-se.** Valores das três repetições (r1 · r2 · r3):

| | Fixa (2 réplicas) | Elástica (2 → 4 → 2) |
|---|---:|---:|
| `p95` na 2.ª metade do pico (ms) | 99 · 23 178 · 22 987 | 529 · 30 666 · 30 328 |
| Pedidos com erro | 0 · 375 · 222 | 0 · 967 · 661 |
| Réplica·segundo do `lms-authnusers` | 838 · 839 · 838 | 1 234 · 1 430 · 1 362 (+47 · +70 · +63 %) |
| Tempo com as réplicas novas prontas, num pico de 180 s | — | 50 · 0 · 13 s |

- **O que isto diz:** acrescentar réplicas a um *host* sem CPU livre não acrescenta capacidade; gasta-a a arrancar.
- **O que não diz:** que 4 réplicas quentes, com CPU para as alimentar, sirvam pior do que 2. Na r1, a única com tempo para o mostrar, o `p95` desceu de 2,0 s para 170 ms depois de elas ficarem prontas, com metade da CPU por réplica.
- **Reserva:** a máquina esteve mais lenta na r2 e na r3, sem causa confirmada. Na 2.ª metade do pico, a elástica foi pior nas três, mas a dimensão da diferença não é conclusiva.

**Overhead de infraestrutura** (Traefik, RabbitMQ, MongoDB e as 4 bases de dados PostgreSQL):

| | A 20 pedidos/s | A 180, fixa | A 180, elástica |
|---|---:|---:|---:|
| Memória (MiB) | 616–705 | 697–737 | 712–755 |
| CPU (100 % = 1 núcleo) | 31–42 % | 66–91 % | 77–136 % |

- **É um custo fixo em memória:** cerca de 0,7 GB dos 4,4 GB do sistema, haja ou não procura. Escalar um serviço quase não o aumenta; já cada réplica do `lms-authnusers` acrescenta cerca de 400 MiB.
- **Não encolhe.** A elasticidade só atua sobre os serviços sem estado. O sistema parado continua a ocupar mais de 4 GB, e é aí que está a maior parte do custo.

## 2. As táticas do `TM-07`, uma a uma

| Tática | Resultado | Porquê |
|---|---|---|
| Escalar só o serviço que é o gargalo | **Confirmada** | A política escolheu o `lms-authnusers` nas três repetições. No P1, seria preciso replicar o monólito inteiro para dar CPU ao *login* |
| Serviços sem estado, réplicas intercambiáveis | **Confirmada** | As réplicas entraram e saíram sem coordenação; 0 erros causados pela retirada |
| Reagir à saturação, e não ao número de pedidos | **Confirmada** | A 60 pedidos/s, acima de `Y`, 0 mudanças: não gastou o que não era preciso |
| Histerese (limiares diferentes, amostras seguidas, `cooldown`) | **Confirmada**, com custo | 0 oscilações, mas são cerca de 40 s da subida e a causa do atraso na descida |
| Escala reativa para absorver um pico | **Refutada** neste ambiente | Demora 109 a 200 s a reagir; só serve para picos bem mais longos do que isso |

## 3. Revisão das hipóteses

| Cenário | Hipótese | Resultado |
|---|---|---|
| `QA-ELAST-01` | Réplicas saudáveis ≤ 60 s, erros < 1 % | **Refutada:** 109 · 200 · 165 s; erros 0 · 2,64 · 1,96 %. Só o arranque são 66 a 161 s |
| `QA-ELAST-02` | De volta a 2 em ≤ 120 s, recursos libertados | **Refutada no tempo:** 89 · 164 · 131 s, só uma cumpre; **confirmada** na libertação |
| `QA-ELAST-03` | 0 mudanças numa procura que as réplicas servem | **Confirmada** nas três |

## 4. O que muda no desenho

1. **O limite do `TM-07` é o tempo de arranque, e não a política.** Mesmo a decidir no instante zero, os 60 s falhariam. Cumpri-los exige uma réplica já pronta ou um arranque muito mais curto (CDS, imagem nativa); afinar limiares não chega.
2. **A elasticidade precisa de folga onde vai crescer.** O arranque passou de 66 s para 161 s quando o *host* ficou sem CPU. Com um só nó, a política deve verificar se há CPU livre antes de escalar.
3. **Sem limite de admissão, a sobrecarga derruba réplicas.** Os *logins* esperam até 30 s por uma ligação à BD, a fila ocupa memória e, na fixa r2, uma réplica foi terminada por exceder os 640 MiB. Um limite curto transforma essa fila numa recusa imediata, como já se fez no *gateway* depois da [`#56`](availability-experiments.md). Protege melhor o serviço do que mais réplicas. Depois da campanha, a `#37` desligou o `open-in-view` do `lms-authnusers`, e o *login* deixou de ocupar a ligação à BD durante o bcrypt; o efeito sob carga não foi medido, e o limite de admissão continua por fazer.
4. **O gargalo é CPU de um cálculo propositadamente caro.** O bcrypt não se resolve com *cache* nem com BD. Baixar o seu custo poupava CPU à custa da segurança; preferimos pagar em réplicas ou limitar *logins* simultâneos.
5. **O isolamento entre serviços é lógico, e não físico.** Num só *host*, escalar o *login* fez subir o `p95` de ler um livro, na 2.ª metade do pico, de 15 · 30 · 29 ms (fixa) para 88 · 537 · 494 ms. Limites de CPU por contentor não chegam se a soma exceder a máquina: é preciso reservar CPU ou ter mais nós.

**Mantém-se o `TM-07`.** A decisão de escalar por serviço está certa e a escolha do gargalo funcionou. O que se revê é a expectativa: serve para subidas de procura de vários minutos em máquinas com folga, e não para picos curtos. Como os picos previstos são raros, a configuração fixa de 2 réplicas continua a ser a base: na escada de `2026-12-31` serviu 160 pedidos/s, quatro vezes o `Y` assumido, com `p95` de 120 ms. Esse limite desce quando a máquina está mais lenta: na `#57`, 140 já foram demais.

## 5. Transita para a revisão (`#58`)

Respondido na [revisão das decisões](add-review.md#21-tm-07--escala-horizontal-por-serviço). Ficam por fazer:

- Limitar os *logins* em espera no `lms-authnusers`.
- Condição de CPU livre na política e `cooldown` contado a partir da decisão (`#57`): feitos na política `1.0`, por medir no laço. A `1.1` [limita o primeiro ao laço](../../ODSOFT/measurement/scaling-scripts.md#43-a-regra-da-cpu-do-host-falhou).
- Repetir com vários nós ou com o k6 noutra máquina (`#45`), para medir o ganho com as réplicas quentes.
