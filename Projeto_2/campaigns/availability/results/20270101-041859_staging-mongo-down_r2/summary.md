# Resumo de Execução — `20270101-041916_staging-mongo-down_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-mongo-down` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T04:19:16Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1688 | 13.98 | 8.15 | 3004.02 | 3005.14 | 3009.93 | 21.327 | 78.673 | 78.67 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1328`, `4xx=0`, `5xx=360`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 78.673 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 121 | 74 | 61.157 | 47 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.1 | primeira falha observada |
| TTR | 49.1 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T04:20:26.856Z` | `fault_injected` | MongoDB killed and kept down for 40 s |
| `2027-01-01T04:21:06.897Z` | `dependency_returning` | mongo started again (1 replica(s)) |
| `2027-01-01T04:21:13.349Z` | `dependency_back` | mongo healthy |
| `2027-01-01T04:21:24.015Z` | `read_model_rebuilt` | the 8712 books of that moment are in MongoDB |
| `2027-01-01T04:21:24.332Z` | `outbox_drained` | no event waiting for more than 2 s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.wm4l9b14x9dnltzb4yzild87u` | 57 | 5.03 | 10.27 | 22.24 | 347.44 | 353.50 |
| `lms-avail_authnusers.2.w6ei0qjgbddpor3q25brdq4px` | 57 | 4.43 | 10.43 | 14.83 | 351.48 | 356.20 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 57 | 15.04 | 72.79 | 75.68 | 424.14 | 426.30 |
| `lms-avail_books-command.2.rv9p9nn2bhw4f69i1bmy46d3m` | 57 | 16.08 | 77.68 | 81.19 | 426.98 | 429.30 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 57 | 12.97 | 59.03 | 79.42 | 305.90 | 311.80 |
| `lms-avail_books-query.2.l293os7fsydttvct2qmcfzy0z` | 57 | 14.95 | 62.15 | 102.93 | 308.50 | 314.40 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 57 | 4.86 | 12.44 | 12.85 | 85.45 | 96.52 |
| `lms-avail_gateway.2.oix03cjizabtsmznyxu0fnbd8` | 57 | 4.61 | 12.78 | 15.64 | 79.63 | 85.04 |
| `lms-avail_lendings.1.lkipqmiuxnlmfwmpgy5clsfzl` | 57 | 13.91 | 54.85 | 66.71 | 347.51 | 349.40 |
| `lms-avail_lendings.2.qp8wbo25lqk1c3hxwac6f74n1` | 57 | 15.97 | 57.31 | 65.13 | 356.28 | 362.50 |
| `lms-avail_mongo-books.1.ec7bcyp1ozp6a507ankyje467` | 23 | 63.03 | 136.54 | 151.29 | 205.40 | 303.50 |
| `lms-avail_mongo-books.1.l6ca3tp0nlqgbjq49seukiktb` | 15 | 6.85 | 40.47 | 45.88 | 205.13 | 311.10 |
| `lms-avail_postgres-books.1.j94x4k0ybf4qjt9xw42eudab7` | 57 | 22.40 | 103.84 | 114.11 | 111.28 | 135.40 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 57 | 13.78 | 53.25 | 60.51 | 73.64 | 81.39 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 57 | 2.30 | 9.02 | 12.68 | 59.38 | 67.70 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 57 | 1.77 | 7.09 | 10.61 | 53.54 | 58.89 |
| `lms-avail_rabbitmq.1.vrym7r1k8i20h5dlmvcemyw7s` | 57 | 58.65 | 262.27 | 306.73 | 226.95 | 364.20 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 57 | 2.29 | 5.55 | 10.09 | 359.13 | 362.50 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 57 | 2.33 | 5.58 | 11.05 | 355.99 | 361.20 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 57 | 2–2 | 2–2 |
| `lms-avail_books-command` | 57 | 2–2 | 2–2 |
| `lms-avail_books-query` | 57 | 2–2 | 2–2 |
| `lms-avail_gateway` | 57 | 2–2 | 2–2 |
| `lms-avail_lendings` | 57 | 2–2 | 2–2 |
| `lms-avail_mongo-books` | 57 | 0–1 | 0–1 |
| `lms-avail_postgres-books` | 57 | 1–1 | 1–1 |
| `lms-avail_postgres-lendings` | 57 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 57 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 57 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 57 | 1–1 | 1–1 |
| `lms-avail_readers` | 57 | 2–2 | 2–2 |
