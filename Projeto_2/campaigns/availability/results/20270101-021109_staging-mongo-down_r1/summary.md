# Resumo de Execução — `20270101-021126_staging-mongo-down_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-mongo-down` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T02:11:26Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1674 | 13.98 | 11.40 | 3004.58 | 3005.65 | 3024.77 | 21.087 | 78.913 | 78.91 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1321`, `4xx=0`, `5xx=353`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 78.913 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 121 | 76 | 62.810 | 45 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.5 | primeira falha observada |
| TTR | 47.5 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T02:12:35.522Z` | `fault_injected` | MongoDB killed and kept down for 40 s |
| `2027-01-01T02:13:15.962Z` | `dependency_returning` | mongo started again (1 replica(s)) |
| `2027-01-01T02:13:22.114Z` | `dependency_back` | mongo healthy |
| `2027-01-01T02:13:31.752Z` | `read_model_rebuilt` | the 8561 books of that moment are in MongoDB |
| `2027-01-01T02:13:32.114Z` | `outbox_drained` | no event waiting for more than 2 s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.wm4l9b14x9dnltzb4yzild87u` | 56 | 5.59 | 12.91 | 15.09 | 337.14 | 342.60 |
| `lms-avail_authnusers.2.w6ei0qjgbddpor3q25brdq4px` | 56 | 6.34 | 14.47 | 33.31 | 340.78 | 345.90 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 56 | 21.39 | 89.00 | 99.23 | 423.41 | 436.70 |
| `lms-avail_books-command.2.rv9p9nn2bhw4f69i1bmy46d3m` | 56 | 22.82 | 89.20 | 100.43 | 428.74 | 436.00 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 56 | 22.82 | 99.99 | 102.29 | 304.09 | 306.80 |
| `lms-avail_books-query.2.l293os7fsydttvct2qmcfzy0z` | 56 | 25.84 | 102.31 | 103.05 | 313.17 | 323.70 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 56 | 4.93 | 13.25 | 16.22 | 79.48 | 87.89 |
| `lms-avail_gateway.2.oix03cjizabtsmznyxu0fnbd8` | 56 | 4.84 | 12.78 | 17.94 | 58.82 | 62.54 |
| `lms-avail_lendings.1.lkipqmiuxnlmfwmpgy5clsfzl` | 56 | 26.80 | 97.59 | 103.05 | 339.88 | 350.50 |
| `lms-avail_lendings.2.qp8wbo25lqk1c3hxwac6f74n1` | 56 | 24.50 | 82.93 | 102.28 | 347.93 | 354.70 |
| `lms-avail_mongo-books.1.l6ca3tp0nlqgbjq49seukiktb` | 22 | 57.27 | 97.45 | 122.93 | 217.04 | 308.20 |
| `lms-avail_mongo-books.1.rodauz0hblua42g75pu10vbfh` | 15 | 6.57 | 35.15 | 50.19 | 122.40 | 125.30 |
| `lms-avail_postgres-books.1.j94x4k0ybf4qjt9xw42eudab7` | 56 | 23.05 | 99.87 | 105.43 | 89.91 | 118.20 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 56 | 13.10 | 45.81 | 57.26 | 72.54 | 79.79 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 56 | 1.96 | 6.99 | 9.76 | 59.44 | 67.99 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 56 | 1.56 | 6.87 | 10.29 | 57.88 | 63.01 |
| `lms-avail_rabbitmq.1.vrym7r1k8i20h5dlmvcemyw7s` | 56 | 53.58 | 268.08 | 331.60 | 212.83 | 344.60 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 56 | 3.07 | 7.10 | 20.91 | 360.53 | 362.80 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 56 | 3.17 | 7.43 | 18.65 | 363.71 | 366.70 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 56 | 2–2 | 2–2 |
| `lms-avail_books-command` | 56 | 2–2 | 2–2 |
| `lms-avail_books-query` | 56 | 2–2 | 2–2 |
| `lms-avail_gateway` | 56 | 2–2 | 2–2 |
| `lms-avail_lendings` | 56 | 2–2 | 2–2 |
| `lms-avail_mongo-books` | 56 | 0–1 | 0–1 |
| `lms-avail_postgres-books` | 56 | 1–1 | 1–1 |
| `lms-avail_postgres-lendings` | 56 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 56 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 56 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 56 | 1–1 | 1–1 |
| `lms-avail_readers` | 56 | 2–2 | 2–2 |
