# Campanha de elasticidade: subida e descida da procura

**Autor:** Gonçalo Neto (`1260529`) · **Issue:** [`#55`](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/55) (`ISSUE-26`) · **Requisito:** ODSOFT NFR 2 (uso parcimonioso de *hardware*) · **Campanha:** `C-ELAST` do [protocolo](measurement-protocol.md) (`v1.0-frozen`), em `2026-12-31` · **Interpretação arquitetural (ARQSOFT):** [elasticity-experiments](../../ARQSOFT/evaluation/elasticity-experiments.md) · **Scripts:** [`campaigns/elasticity/`](../../../campaigns/elasticity/README.md)

> **Resultado (3 repetições oficiais):** o ciclo automático 2 → 4 → 2 funciona sempre, sem oscilar e libertando as réplicas. **Os tempos falham os objetivos:** a subida demora 109 a 200 s em vez de 60, e a descida só cumpriu os 120 s numa das três. Num só *host* sem CPU livre, **escalar piorou o serviço durante o pico**. A 60 pedidos/s a política não escalou, como se pretendia.

## 1. Desenho

- **Perfil:** 60 s a 20 pedidos/s → 180 s a 180 → 180 s a 20. A mudança é instantânea, para se saber a partir de quando contar. Carga em malha aberta, com o mesmo *mix* da [`C-LOAD`](load-testing-staging.md) e 30 s de *warm-up* à parte.
- **Três modos, três repetições:** `fixed` (2 réplicas sempre), `elastic` (a política decide) e `hold` (a política decide, mas o pico é de 60 pedidos/s). Na segunda repetição a ordem inverte-se.
- **Política:** a da [`#57`](scaling-scripts.md), sem alterações, avaliada de 10 em 10 s sobre os últimos 30 s, com passo de 2 réplicas e o serviço escolhido por ela (`auto`).
- **Ambiente:** Staging em Swarm num portátil com 8 CPU lógicos e 7,6 GB para o Docker, com o k6 na mesma máquina. Código e imagens do *commit* `f503465`, sem alterações por gravar (`dirty: false`).

**Porquê 180 pedidos/s:** a regra dos [cenários](evaluation-scenarios.md) é usar a menor taxa que ultrapasse um limiar da política. A [escada](../../../campaigns/elasticity/results/20261231-103330_staircase/staircase_r1/elasticity.md) feita antes da campanha, com 30 s por patamar:

| Pedidos/s | 140 | 160 | **180** | 200 |
|---|---:|---:|---:|---:|
| CPU por réplica do `authnusers` (limiar 70 %) | 69 % | 75 % | **93 %** | 92 % |
| `p95` (limiar 300 ms) | 148 ms | 120 ms | **305 ms** | 429 ms |

A 160 a CPU já passava o limiar, mas por pouco. Ficou 180 porque passa os dois limiares e permite comparar com a campanha preliminar. O `lms-authnusers` é o serviço que satura, porque o *login* calcula bcrypt.

## 2. Resultados

Valores das três repetições (r1 · r2 · r3). [Resumo gerado](../../../campaigns/elasticity/results/20261231-103713_c-elast/campaign-summary.md) e dados brutos na mesma pasta.

![Série temporal: procura, réplicas, CPU, RAM e latência](../../../campaigns/elasticity/results/20261231-103713_c-elast/timeline.svg)

| Cenário | Critério | Medido | Mediana | |
|---|---|---:|---:|---|
| `OP-ELAST-01` / `QA-ELAST-01` | Réplicas novas saudáveis ≤ 60 s depois do limiar | 109 · 200 · 165 s | 165 s | ❌ |
| | Erros < 1 % (pico) | 0 · 2,64 · 1,96 % | 1,96 % | ❌ na r2 e na r3 |
| `OP-ELAST-01` / `QA-ELAST-02` | De volta a 2 réplicas ≤ 120 s | 89 · 164 · 131 s | 131 s | ❌ só a r1 cumpre |
| | 0 erros causados pela retirada | 0 · 0 · 0 | 0 | ✅ |
| | Memória do serviço, do máximo ao fim | 1 556 → 757 · 1 876 → 1 072 · 1 864 → 1 018 MiB | | ✅ |
| `OP-ELAST-02` / `QA-ELAST-03` | 0 mudanças a 60 pedidos/s | 0 · 0 · 0 | 0 | ✅ |
| | No máximo uma subida e uma descida no ciclo | 1 + 1 em todas | | ✅ |

**Fixa e elástica, no mesmo pico:**

| | Fixa | Elástica |
|---|---:|---:|
| `p95`, 1.ª metade do pico (ms) | 96 · 3 482 · 3 611 | 134 · 2 034 · 2 405 |
| `p95`, 2.ª metade do pico (ms) | 99 · 23 178 · 22 987 | 529 · 30 666 · 30 328 |
| Pedidos com erro (execução toda) | 0 · 375 · 222 | 0 · 967 · 661 |
| CPU do *host*, 2.ª metade do pico | 64 · 75 · 76 % | 85 · 99 · 99 % |
| Custo do `authnusers` (réplica·segundo) | 838 · 839 · 838 | 1 234 · 1 430 · 1 362 |

**As repetições 2 e 3 correram numa máquina mais lenta** ([secção 4](#4-limites)). Na r1, 2 réplicas serviram o pico sem dificuldade; nas outras saturaram logo no início. As três contam: o protocolo não permite escolher as melhores.

## 3. Interpretação operacional

### 3.1 Para onde vai o tempo da subida

| Etapa | r1 | r2 | r3 |
|---|---:|---:|---:|
| Do limiar à decisão | 42 s | 39 s | 39 s |
| Da decisão às réplicas saudáveis | 66 s | 161 s | 126 s |

- **Decidir demora 40 s por desenho,** e é estável: a média de 30 s tem de encher com amostras do pico, e o limiar tem de ser ultrapassado em duas avaliações seguidas.
- **O arranque, sozinho, já excede os 60 s,** e varia muito com a CPU livre: 66 s com o *host* a 85 %, 126 e 161 s com ele a 99 %. É mais lento precisamente quando faz mais falta.
- **As réplicas chegaram tarde:** 50 s antes do fim do pico na r1, 13 s antes na r3 e **já depois do pico** na r2.

### 3.2 A descida depende da subida

A regra só permite descer 120 s depois de as réplicas novas ficarem prontas. Se elas se atrasam, o `cooldown` ainda está a contar quando a procura já desceu:

| | r1 | r2 | r3 |
|---|---:|---:|---:|
| Réplicas prontas, em relação à descida da procura | 50 s antes | 22 s depois | 13 s antes |
| Descida concluída | 89 s | 164 s | 131 s |

**A correção do laço funcionou** (`#57`, `2026-12-30`): as amostras de CPU baixa já contam durante o `cooldown`, e a ordem de descer saiu na primeira avaliação depois dele nas três repetições. Já não há espera a mais no fim, mas isso não chega.

**O que resolvia:** contar o `cooldown` a partir da decisão, e não de as réplicas ficarem prontas, mantendo as 3 amostras seguidas. Aplicado às decisões gravadas, a descida passaria para cerca de 47, 90 e 89 s, todas dentro do objetivo. É um cálculo, por ensaiar.

### 3.3 Histerese e oscilação

- **Não houve oscilação:** uma subida e uma descida por ciclo, nas três repetições.
- **A 60 pedidos/s nada mudou,** mesmo com a máquina mais lenta (hold r3).
- **O custo desta estabilidade é a lentidão** descrita acima. Encurtar a janela aproxima a subida dos 60 s, mas não chega, porque só o arranque já os ultrapassa.

### 3.4 Porque é que escalar piorou o serviço

1. **As réplicas novas gastam o CPU que faltava.** Na r1, o `p95` passou de 97 para 235 ms nos 10 s a seguir à ordem de escala e chegou a 2,0 s durante o arranque, com o *host* a passar de 66 para 94 %. A fixa manteve-se nos 100 ms.
2. **Depois de prontas, ajudaram.** Ainda na r1, a CPU por réplica desceu de 90 para 43 % e o `p95` para 170 ms. É o único sinal do ganho de ter 4 réplicas, e só se viu porque houve 50 s de pico para o ver. Mesmo assim, ficou acima dos 102 ms da fixa.
3. **Com a máquina saturada, a fila já não se desfez.** Na r2 e na r3 todos os erros foram *logins*: `503` ao fim de 30 s à espera de uma ligação à BD, com o *host* a 99 %. A elástica falhou 2,6 e 3,0 vezes mais pedidos do que a fixa. Foi medido com o `open-in-view` ativo no `lms-authnusers`, desligado desde `2027-01-01` ([o que mudou](scaling-scripts.md#42-execuções-oficiais-v10-frozen-n--3-2027-01-01)).

Isto confirma, com três repetições, o que o ensaio preliminar da [`#57`](scaling-scripts.md#4-resultados-c-scale) já tinha indicado. **Não prova que 4 réplicas quentes sirvam pior do que 2:** na campanha oficial da `#57`, com as 4 prontas antes da carga, serviram [muito melhor](scaling-scripts.md#42-execuções-oficiais-v10-frozen-n--3-2027-01-01).

### 3.5 Uma réplica foi terminada por falta de memória

Na `fixed` r2, ao fim de 170 s de pico, o sistema terminou uma das duas réplicas do `lms-authnusers` (`OOMKilled`, saída 137) por exceder o limite de 640 MiB. A memória do serviço tinha crescido 11 % com a fila de *logins*.

- **Efeito:** 219 dos 375 erros dessa execução aconteceram nos 5 s seguintes. Uma só réplica serviu os pedidos durante cerca de 65 s, até o Swarm ter a substituta pronta.
- **O que mostra:** a sobrecarga não se traduz só em lentidão. Com tempo suficiente, a fila gasta a memória e derruba réplicas, o que aumenta a fila das restantes.
- **O que a evitava:** limitar os *logins* em espera, e não dar mais memória, que só adiava o problema.

### 3.6 Libertação de recursos

Os contentores saíram 8 a 9 s depois da decisão, sem pedidos falhados por isso. Na r1 e na r3 a memória voltou ao valor inicial, ou a menos. Na r2 ficaram 303 MiB a mais: as duas réplicas que restaram cresceram durante a sobrecarga, e a JVM não devolve logo essa memória ao sistema.

## 4. Limites

- **As repetições não são equivalentes.** Fora do pico, com os mesmos 20 pedidos/s, a mediana do *login* foi de 77 a 83 ms na fixa e na elástica da r1, e de 94 a 103 ms nas da r2 e da r3 (na `hold`: 113, 75 e 94 ms, por isso não é um abrandamento contínuo). É trabalho de CPU puro, por isso indica que o processador esteve mais lento. Na campanha preliminar aconteceu o mesmo (de 75 para 116 a 121 ms). A causa não foi confirmada; o abrandamento do portátil por temperatura ou energia é a mais provável.
- **Por isso, fixa e elástica comparam-se dentro da mesma repetição.** Na 2.ª metade do pico, a elástica foi sempre pior; o tamanho da diferença não é conclusivo.
- **Uma só máquina,** com o k6 a disputar os mesmos núcleos e outras aplicações abertas, com pouco uso de CPU. É uma medição do pior caso para a elasticidade.
- **O `lms-readers` correu com 1 réplica,** por falta de memória. Não recebe pedidos deste *mix*.
- **O laço só vê CPU.** Lê o `container-metrics.csv`, que não tem o `p95` nem os pedidos por servir, embora a política os inclua. Aqui a CPU bastou, mas uma saturação sem CPU alta (BD, *broker*) passaria despercebida.

## 5. Campanha preliminar

A [primeira campanha](../../../campaigns/elasticity/results/20261230-151840_c-elast/campaign-summary.md) (`2026-12-30`, 2 repetições, protocolo `v0.11-pre-freeze`) fica arquivada e não entra nas medianas: usou imagens e um laço de escala anteriores.

| | Preliminar | Oficial |
|---|---:|---:|
| Subida (≤ 60 s) | 145 · 146 s | 109 · 200 · 165 s |
| Descida (≤ 120 s) | 124 · 132 s | 89 · 164 · 131 s |
| Mudanças a 60 pedidos/s | 0 · 0 | 0 · 0 · 0 |
| Erros por falta de ligação à BD | `401` | `503`, depois da correção `f18f53d` |

As conclusões são as mesmas. O que a oficial corrige é a ideia de que os tempos se repetiam: dependem da CPU livre.

## 6. Recomendações

| # | Mudança | Efeito esperado | Onde |
|---|---|---|---|
| 1 | Limitar os *logins* em espera e baixar o *timeout* do HikariCP (30 s) | Recusa rápida em vez de uma fila que gasta memória e derruba réplicas | `lms-authnusers`, por fazer. Desde `2027-01-01` o *login* já não ocupa a ligação à BD durante o bcrypt (`#37`), por medir |
| 2 | Contar o `cooldown` da descida a partir da decisão | Descida em cerca de 47 a 90 s, dentro do objetivo | **Feito** na política `1.0` (`#57`), por medir |
| 3 | Não escalar com o *host* acima de um limite de CPU | Evita o agravamento medido | **Feito** na política `1.0` (`#57`), por medir no laço. A `1.1` aplica-o só ao laço: com a escala feita antes do pico, [4 réplicas serviram muito melhor](scaling-scripts.md#43-a-regra-da-cpu-do-host-falhou) |
| 4 | Passo de 1 réplica | Metade do CPU gasto em arranques simultâneos | `--step 1`, a ensaiar |
| 5 | Repetir com folga de CPU e o k6 noutra máquina | Medir o ganho das 4 réplicas, e não só o custo | `#45` |
