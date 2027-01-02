# Testes de Carga em *Staging* — `C-LOAD-STG` (`ODSOFT 3.4`)

> **Issue:** `ISSUE-25` ([#54](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/54)) · **Cadeira:** ODSOFT (`3.4` — 30/150 de C3, 9% global)  
> **Lead:** Daniel Silva (`1231046`) · **Revisão:** Rafael Brandão (`1220879`), nas decisões `TM-01` e `TM-02`; Gonçalo Neto (`1260529`), na revisão cruzada da `#58`  
> **Protocolo:** [`measurement-protocol.md`](measurement-protocol.md) (`v1.0-frozen`, `2026-12-30`)  
> **Artefactos executáveis:** [`Projeto_2/campaigns/load/`](../../../campaigns/load/README.md)  
> **Estado (`2026-12-31`):** 🟢 **Campanha oficial feita** com 3 repetições e a `v1.0-frozen` (secção 2.2). O critério nominal é cumprido: `p95` de 108 ms, `p99` de 183 ms e 0 erros. O Rafael reviu as decisões do `TM-01` e do `TM-02` com estes dados.

---

## 1. Âmbito, Ambiente de *Staging* e Critérios de Aceitação

- **Alvo:** *stack* Docker Swarm `lms-staging` (`http://localhost:8300`, definido em [`staging.env`](../../../infra/environments/staging.env)), com **2 réplicas concorrentes** por serviço aplicacional (`gateway`, `books-command`, `books-query`, `authnusers`, `readers`, `lendings`), limites de `1.0` CPU e `640M` RAM (`-XX:MaxRAMPercentage=55`) e 1 base de dados isolada por serviço.
- **Perfil de carga:** [`load-mix.js`](../../../campaigns/load/load-mix.js) em malha aberta (`constant-arrival-rate`), *warm-up* separado de `30 s`, janela estável de `120 s`, *cool-down* de `30 s`, `n = 3` repetições por nível de carga.
- **Mix `[PRESSUPOSTO #31]`:** 90% leituras de catálogo (`GET /api/books/{isbn}`, `POST /api/books/search`, `GET /api/authors?name=...`) e 10% autenticação/escritas (`POST /api/public/login`, `PATCH /api/books/9789720000019` com VU único e *form-encoding*).
- **Dataset:** 10 livros de *bootstrap* comuns a `Projeto_1` e `lms-books` + 1 ISBN dedicado (`9789720000019`) para escritas de carga + 1 ISBN dedicado (`9789720000026`) para sonda `QA-PERF-03`.

| Perfil | Taxa `[PRESSUPOSTO #31]` | Latência `p95` | Latência `p99` | Taxa de erro (`M3`) | Disponibilidade (`M4` / `M4u`) | Papel |
|---|---|---|---|---|---|---|
| **Nominal** | `20 req/s` | `≤ 300 ms` | `≤ 600 ms` | `< 1%` | Reportar `M4` e `M4u` | Gate de aprovação em *Staging* (`--ci-gate`) |
| **Pico (`>Y`)** | `60 req/s` (`Y = 40 req/s`) | Comparativo | Comparativo | Monitorizar | Reportar `M4` e `M4u` | Saturação, gargalos e base para `ISSUE-28` (`3.5`) |
| **Propagação CQRS (`QA-PERF-03`)** | Sonda concorrente (20 amostras) | `≤ 1000 ms` (nominal) / `≤ 5000 ms` (pico) | Reportar | `0` timeouts | — | Consistência eventual *command → query* |

---

## 2. Resultados Preliminares (`v0.x`) e Oficiais (`v1.0-frozen`)

> **Regra da secção 1.3 do protocolo:** execuções anteriores ao congelamento `v1.0-frozen` ficam registadas apenas como **preliminares** e não se misturam com medianas oficiais.

### 2.1 Ensaio preliminar de `2026-12-29` (`v0.10-pre-freeze`, `n = 1`)

Swarm local de um nó (Docker 29.1.2, Windows 11, 8 CPUs, 20 GB), *commit* `5ccbfc6`, com o `k6` na mesma máquina.

> **Latências inflacionadas pelo script.** O `load-mix.js` desta versão fazia os 8 *logins* de cada ciclo seguidos. O problema foi encontrado neste ensaio e corrigido na `v0.11` ([protocolo, secção 1.3](measurement-protocol.md#13-versões-e-execuções-anteriores-ao-congelamento)). Estes números validam os scripts e mostram o gargalo; não servem para avaliar o critério nem para comparar com execuções posteriores.

| Perfil | `n` | `throughput` (req/s) | `p50` (ms) | `p95` (ms) | `p99` (ms) | Erro `%` | `M4` / `M4u` `%` | `dropped_iterations` | Evidência |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---|
| Staging nominal (2 répl.) | 1/3 | 19,8 | 10,9 | 525,8 | 908,8 | 0 | 100 / 100 | 0 | [`summary`](../../../campaigns/load/results/20261229-212708_staging-nominal_r1/summary.md) |
| Staging pico (2 répl.) | 1/3 | 59,4 | 11,8 | 546,2 | 816,1 | 0 | 100 / 100 | 0 | [`summary`](../../../campaigns/load/results/20261229-212708_staging-peak_r1/summary.md) |

| `p95` por operação (ms) | Livro por ISBN | Pesquisa | Autores | *Login* | Escrita |
|---|---:|---:|---:|---:|---:|
| Nominal | 54,2 | 39,4 | 51,7 | 1052,6 | 130,5 |
| Pico | 49,2 | 47,6 | 28,8 | 921,3 | 123,1 |

- **Critério nominal não cumprido neste ensaio** (`p95` de 526 ms para 300 ms, `p99` de 909 ms para 600 ms). O excesso vem do *login*: as outras operações ficaram abaixo de 131 ms.
- **Efeito da correção.** Em verificações de 45 s a 20 pedidos/s no mesmo Staging, não arquivadas, o `p95` total passou de 220 ms (rajada) para 107 ms (intercalado, passo 37) e 96 ms (passo 89, o adotado). São curtas e com uma repetição cada; a medição que conta é a da `v0.11`.
- **Por explicar:** mesmo com a rajada, a verificação curta deu 220 ms e a campanha 526 ms. A campanha correu logo depois de criar as segundas réplicas, o que pode ter contado, mas não foi verificado.

### 2.2 Execuções oficiais (`v1.0-frozen`, `n = 3`, noite de `2026-12-30` para `31`)

Staging criado de novo com as imagens do *commit* `55bc040`, 2 réplicas por serviço e repositório sem alterações por submeter. Nas 6 execuções, os *probes* das 10 réplicas aplicacionais responderam sempre `200` (`container-metrics.csv`). Mesma máquina do ensaio. Valores: mediana das 3 repetições.

| Perfil | Débito, req/s (IQR) | `p50` (ms) | `p95`, ms (mín.–máx.; IQR) | `p99`, ms (mín.–máx.) | Erros | `M4` / `M4u` | Critério | Evidência |
|---|---:|---:|---:|---:|---:|---:|---|---|
| Nominal, 20 req/s | 19,97 (0,02) | 8,66 | 107,60 (106,77–109,03; 1,13) | 183,45 (172,95–190,59) | 0 % | 100 % / 100 % | **Cumprido** (≤ 300 e ≤ 600 ms) | [resumo](../../../campaigns/load/results/staging-nominal-summary.md) |
| Pico, 60 req/s | 59,92 (0,02) | 6,93 | 116,95 (110,89–123,63; 6,37) | 189,01 (175,62–197,03) | 0 % | 100 % / 100 % | Comparativo | [resumo](../../../campaigns/load/results/staging-peak-summary.md) |

O `k6` lançou todos os pedidos previstos (0 `dropped_iterations`), 28 823 no total das 6 execuções.

| `p95` por operação, ms (mín.–máx.) | Livro por ISBN | Pesquisa | Autores | *Login* | Escrita |
|---|---:|---:|---:|---:|---:|
| Nominal | 18,7 (16,5–21,1) | 23,7 (21,9–31,8) | 22,0 (21,5–27,9) | 220,4 (219,4–233,9) | 55,2 (50,9–64,1) |
| Pico | 18,8 (17,7–19,9) | 19,0 (18,6–22,9) | 17,5 (17,3–21,8) | 240,1 (217,3–253,6) | 61,5 (55,4–76,5) |

| Propagação até às consultas (`QA-PERF-03`) | Amostras | `p95` das 3 repetições (ms) | Limite | Resultado |
|---|---:|---:|---:|---|
| Nominal | 60/60, 0 *timeouts* | 328 · 344 · 347 | 1 000 ms | **Cumprido** |
| Pico | 60/60, 0 *timeouts* | 361 · 346 · 360 | 5 000 ms | **Cumprido** |

---

## 3. Análise Operacional, Variabilidade e Gargalos

**Triplicar a carga quase não mexe na latência.** De 20 para 60 pedidos/s, o `p95` sobe 9 % e o `p99` 3 %. A mediana até desce, de 8,7 para 6,9 ms, o que é compatível com a JVM já aquecida: as execuções de pico correm sempre depois das nominais.

**As repetições concordam.** O `p95` varia 2 % entre a melhor e a pior repetição em carga nominal e 11 % no pico. O ensaio preliminar tinha dado 526 e 546 ms; a diferença é compatível com as rajadas de *logins* da `v0.10`, já corrigidas, mas também mudaram as imagens. Os dois conjuntos não se comparam.

**A segunda réplica não baixa a latência a estas cargas.** Com 1 réplica por serviço, o `p95` no pico foi de 95 ms, contra 117 ms com 2 ([comparação](../../ARQSOFT/evaluation/performance-experiments.md#21-resultados-v10-frozen-n--3-noite-de-2026-12-30-para-31)). O ganho de ter mais réplicas só aparece perto da saturação, como se mediu na [`#57`](scaling-scripts.md#42-execuções-oficiais-v10-frozen-n--3-2027-01-01).

**O gargalo é o *login*, e não o catálogo.** O *login* é 8 % dos pedidos, mas tem um `p95` dez vezes maior do que o das leituras, porque calcula bcrypt. É ele que define o `p95` total.

| CPU média por réplica (limite: 100 %) | Nominal | Pico |
|---|---:|---:|
| `authnusers` | 12,8 % | 32,5 % |
| `rabbitmq` | 21,0 % | 21,8 % |
| `books-query` | 12,0 % | 13,1 % |
| `mongo-books` | 8,4 % | 11,4 % |
| `gateway` | 5,2 % | 8,8 % |
| `books-command` | 4,2 % | 4,5 % |

O `authnusers` é o único que cresce com a carga de forma relevante. O RabbitMQ gasta o mesmo com e sem pico: é custo fixo, e não um gargalo. O ambiente inteiro usa cerca de 4,1 GiB de memória.

**Ponto de saturação: entre 140 e 180 pedidos/s** (exploratório, 1 repetição, patamares de 45 s, [dados](../../../campaigns/load/results/20261231-003400_staging-staircase_r1/stages-summary.md)):

| Pedidos/s | Respostas/s | `p95` (ms) | `p99` (ms) | Erros | Por lançar | CPU do `authnusers` |
|---:|---:|---:|---:|---:|---:|---:|
| 60 | 59,3 | 131 | 193 | 0 | 0 | 35 % |
| 100 | 99,6 | 148 | 330 | 0 | 0 | 62 % |
| 140 | 138,9 | 268 | 1 890 | 0 | 1 | 92 % |
| 180 | 171,1 | 1 057 | 16 137 | 4 | 19 | 98 % |
| 220 | 107,9 | 30 344 | 35 594 | 173 | 4 107 | 100 % |

Cada resposta conta no patamar em que chegou. Depois do último chegaram mais 598, 269 delas com erro.

![Respostas por segundo e p95 do Staging, de 60 a 220 pedidos/s](../../../campaigns/load/results/charts/staging-saturation.svg)

*Gráfico gerado a partir dos dados com o [`plot_load.py`](../../../campaigns/load/plot_load.py).*

A partir de 180 pedidos/s o `authnusers` fica sem CPU e forma-se fila. **Os *logins* passam a falhar, e o catálogo quase não:** dos 446 erros, 442 são *logins*. Metade (226) são `503` ou `504`; os outros 220 ficaram sem resposta, quase todos ao fim dos 60 s de limite do `k6`. A maioria dos `503` chega ao fim de cerca de 30 s, como na [`#57`](scaling-scripts.md#42-execuções-oficiais-v10-frozen-n--3-2027-01-01), onde a causa foi a espera por uma ligação à BD.

Repetiu-se a escada duas vezes com mais aquecimento, mas o portátil já estava muito mais lento: a 60 pedidos/s, o `authnusers` gastou 49 % e 54 % do CPU, em vez dos 32,5 % oficiais. Aí a latência disparou logo aos 100 pedidos/s e houve 772 e 818 erros, todos em *logins* ([1.ª](../../../campaigns/load/results/20261231-005003_staging-staircase-warm_r1/stages-summary.md), [2.ª](../../../campaigns/load/results/20261231-015151_staging-staircase-warm_r2/stages-summary.md)). **O intervalo de 140 a 180 vale para a máquina à velocidade das medições oficiais.**

**No pipeline:** o mesmo comando pode servir de *gate* (`run-load.sh --target staging --profile nominal --ci-gate`), mas nenhum pipeline o chama: a campanha correu fora do Jenkins. Com estes valores, há folga de quase três vezes até ao limite de 300 ms.

---

## 4. Ligação Direta à `ISSUE-28` (`#57` — Escalabilidade por Scripts, `ODSOFT 3.5`)

Números usados na calibração da [`policy.json`](../../../infra/scaling/policy.json), documentada em [`scaling-scripts.md`](scaling-scripts.md):

| Sinal | Nominal (20) | Pico (60) | 100 req/s | 140 req/s | Limiar | Leitura |
|---|---:|---:|---:|---:|---|---|
| CPU média do `authnusers` | 12,8 % | 32,5 % | 62 % | 92 % | subir > 70 %, descer < 30 % | Avisa entre 100 e 140 pedidos/s, **antes** de a latência passar o limite |
| `p95` total | 108 ms | 117 ms | 148 ms | 268 ms | subir > 300 ms, descer < 180 ms | Só avisa depois dos 140, já perto da saturação |
| Pedidos por lançar | 0 | 0 | 0 | 1 | subir > 0 | Confirma a saturação, mas tarde |

As colunas de 20 e 60 são oficiais; as de 100 e 140 vêm da escada exploratória.

- **Os limiares provisórios servem,** e passaram a definitivos na política `1.0`. O pico de 60 pedidos/s não dispara nenhum, por isso duas réplicas chegam. É o CPU que deve mandar na subida.
- **O serviço a escalar é o `authnusers`,** e não o `books-query`, que era o alvo por omissão da política.
- **Descer é seguro.** Com 4 réplicas a 60 pedidos/s, cada uma ficaria perto de 16 % (estimativa: metade dos 32,5 %), abaixo dos 30 %. Depois de voltar a 2, os 32,5 % ficam longe dos 70 %, e o sistema não oscila.
- **Para a `C-SCALE`,** a menor taxa desta escada que passa um limiar é 140 pedidos/s.

---

## 5. Ameaças à Validade e Limitações

1. **Gerador na mesma máquina:** o `k6` e o `lms-staging` disputaram os mesmos 8 CPU lógicos, o que pode ter aumentado as latências, sobretudo o `p99`. O CPU total da máquina não foi registado, por isso o efeito não está quantificado.
2. **Amostragem de `docker stats` (~2 s):** micro-picos `< 1 s` não são capturados; `M4`/`M4u` assentam no fluxo contínuo de pedidos do `k6`.
3. ***Dataset* sintético reduzido (10 livros):** não representa volume de produção; útil para comparação controlada entre versões/configurações (`2` vs. `4` réplicas na `ISSUE-28`). A pesquisa com 5 000 livros foi medida à parte ([`C-CATALOG`](../../ARQSOFT/evaluation/performance-experiments.md#24-pesquisa-num-catálogo-grande-c-catalog)).
4. **Limites sem confirmação do PO:** são pressupostos do grupo (`#31`), fixados no protocolo antes das execuções oficiais.
5. **Três repetições seguidas, na mesma noite:** mostram que o resultado se repete nestas condições, mas não medem a variação entre dias ou máquinas.
6. **A velocidade do portátil muda sob carga prolongada.** Aconteceu nas escadas exploratórias, e não nas execuções oficiais: aí, o CPU gasto pelo mesmo serviço manteve-se estável entre repetições.
7. **O *login* mudou depois destas medições.** Foram feitas com o `open-in-view` ativo no `lms-authnusers`, em que cada *login* ocupava uma ligação à BD também durante o bcrypt. Está desligado desde `2027-01-01` (`c12d535`, `#37`). O efeito sob carga não foi medido e pode mudar o ponto de saturação e os erros acima dele; o custo de CPU do bcrypt é o mesmo.
