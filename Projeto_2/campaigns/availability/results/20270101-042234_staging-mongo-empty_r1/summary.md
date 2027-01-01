# Resumo de Execução — `20270101-042251_staging-mongo-empty_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-mongo-empty` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T04:22:51Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2039 | 13.98 | 7.27 | 3003.78 | 3004.85 | 3007.82 | 19.912 | 82.639 | 80.09 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1633`, `4xx=52`, `5xx=354`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 80.088 % (`4xx inesperados=52`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 147 | 102 | 69.388 | 45 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.5 | primeira falha observada |
| TTR | 47.5 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T04:24:00.453Z` | `fault_injected` | MongoDB killed and kept down for 40 s, data volume deleted |
| `2027-01-01T04:24:40.484Z` | `dependency_returning` | mongo started again (1 replica(s)) |
| `2027-01-01T04:24:46.641Z` | `dependency_back` | mongo healthy |
| `2027-01-01T04:25:22.940Z` | `read_model_rebuilt` | the 8863 books of that moment are in MongoDB |
| `2027-01-01T04:25:23.219Z` | `outbox_drained` | no event waiting for more than 2 s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.wm4l9b14x9dnltzb4yzild87u` | 69 | 4.85 | 11.14 | 28.70 | 345.19 | 353.00 |
| `lms-avail_authnusers.2.w6ei0qjgbddpor3q25brdq4px` | 69 | 4.48 | 9.94 | 14.50 | 348.38 | 357.00 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 69 | 14.08 | 69.68 | 85.92 | 422.29 | 430.20 |
| `lms-avail_books-command.2.rv9p9nn2bhw4f69i1bmy46d3m` | 69 | 14.52 | 73.21 | 77.72 | 424.61 | 431.10 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 69 | 12.43 | 62.65 | 91.35 | 300.99 | 303.60 |
| `lms-avail_books-query.2.l293os7fsydttvct2qmcfzy0z` | 69 | 13.56 | 62.57 | 103.89 | 298.67 | 302.10 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 69 | 5.10 | 11.65 | 16.21 | 89.28 | 104.00 |
| `lms-avail_gateway.2.oix03cjizabtsmznyxu0fnbd8` | 69 | 4.60 | 12.49 | 17.42 | 81.73 | 93.18 |
| `lms-avail_lendings.1.lkipqmiuxnlmfwmpgy5clsfzl` | 69 | 12.45 | 51.41 | 57.01 | 341.58 | 349.30 |
| `lms-avail_lendings.2.qp8wbo25lqk1c3hxwac6f74n1` | 69 | 14.70 | 55.40 | 73.17 | 347.66 | 356.00 |
| `lms-avail_mongo-books.1.ec7bcyp1ozp6a507ankyje467` | 15 | 8.47 | 50.77 | 63.49 | 181.41 | 182.40 |
| `lms-avail_mongo-books.1.tfz8eaa65l5w2yl0s1ccmtx8k` | 35 | 64.86 | 168.34 | 209.91 | 212.54 | 314.50 |
| `lms-avail_postgres-books.1.j94x4k0ybf4qjt9xw42eudab7` | 69 | 21.67 | 107.26 | 165.64 | 131.69 | 145.40 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 69 | 12.69 | 54.46 | 62.12 | 78.75 | 86.29 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 69 | 2.17 | 8.88 | 13.15 | 60.50 | 62.60 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 69 | 1.71 | 6.93 | 12.47 | 52.61 | 57.97 |
| `lms-avail_rabbitmq.1.vrym7r1k8i20h5dlmvcemyw7s` | 69 | 48.97 | 260.69 | 371.44 | 234.86 | 364.60 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 69 | 2.91 | 7.20 | 31.55 | 348.34 | 351.60 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 69 | 2.97 | 8.53 | 13.78 | 354.89 | 361.50 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 69 | 2–2 | 2–2 |
| `lms-avail_books-command` | 69 | 2–2 | 2–2 |
| `lms-avail_books-query` | 69 | 2–2 | 2–2 |
| `lms-avail_gateway` | 69 | 2–2 | 2–2 |
| `lms-avail_lendings` | 69 | 2–2 | 2–2 |
| `lms-avail_mongo-books` | 69 | 0–1 | 0–1 |
| `lms-avail_postgres-books` | 69 | 1–1 | 1–1 |
| `lms-avail_postgres-lendings` | 69 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 69 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 69 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 69 | 1–1 | 1–1 |
| `lms-avail_readers` | 69 | 2–2 | 2–2 |
