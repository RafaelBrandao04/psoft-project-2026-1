# Resumo de Execução — `20270101-042649_staging-mongo-empty_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-mongo-empty` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T04:26:49Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1943 | 13.99 | 8.21 | 3003.79 | 3004.72 | 3007.02 | 19.454 | 81.472 | 80.55 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1565`, `4xx=18`, `5xx=360`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 80.546 % (`4xx inesperados=18`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 140 | 94 | 67.143 | 46 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.9 | primeira falha observada |
| TTR | 48.9 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T04:27:59.069Z` | `fault_injected` | MongoDB killed and kept down for 40 s, data volume deleted |
| `2027-01-01T04:28:39.507Z` | `dependency_returning` | mongo started again (1 replica(s)) |
| `2027-01-01T04:28:46.010Z` | `dependency_back` | mongo healthy |
| `2027-01-01T04:29:14.726Z` | `read_model_rebuilt` | the 9040 books of that moment are in MongoDB |
| `2027-01-01T04:29:14.950Z` | `outbox_drained` | no event waiting for more than 2 s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.wm4l9b14x9dnltzb4yzild87u` | 67 | 4.62 | 9.83 | 11.74 | 342.13 | 347.70 |
| `lms-avail_authnusers.2.w6ei0qjgbddpor3q25brdq4px` | 67 | 5.58 | 15.76 | 45.20 | 344.54 | 351.00 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 67 | 14.41 | 75.11 | 91.03 | 423.59 | 436.50 |
| `lms-avail_books-command.2.rv9p9nn2bhw4f69i1bmy46d3m` | 67 | 16.73 | 85.73 | 100.84 | 424.55 | 431.60 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 67 | 12.51 | 64.66 | 101.96 | 297.03 | 304.30 |
| `lms-avail_books-query.2.l293os7fsydttvct2qmcfzy0z` | 67 | 12.72 | 63.41 | 98.08 | 292.89 | 294.80 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 67 | 4.87 | 11.64 | 16.66 | 86.79 | 92.10 |
| `lms-avail_gateway.2.oix03cjizabtsmznyxu0fnbd8` | 67 | 5.08 | 12.20 | 21.60 | 88.43 | 101.60 |
| `lms-avail_lendings.1.lkipqmiuxnlmfwmpgy5clsfzl` | 67 | 11.29 | 31.64 | 37.67 | 334.12 | 337.40 |
| `lms-avail_lendings.2.qp8wbo25lqk1c3hxwac6f74n1` | 67 | 12.94 | 34.80 | 36.18 | 339.47 | 342.40 |
| `lms-avail_mongo-books.1.e5zai0mzmtg50nr7h3m070rd4` | 32 | 56.58 | 138.47 | 203.30 | 212.99 | 315.50 |
| `lms-avail_mongo-books.1.tfz8eaa65l5w2yl0s1ccmtx8k` | 15 | 9.43 | 55.28 | 74.24 | 209.79 | 210.30 |
| `lms-avail_postgres-books.1.j94x4k0ybf4qjt9xw42eudab7` | 67 | 22.23 | 114.94 | 118.49 | 151.29 | 220.90 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 67 | 12.84 | 35.23 | 42.59 | 80.71 | 86.12 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 67 | 2.25 | 8.16 | 12.70 | 62.39 | 63.27 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 67 | 1.82 | 7.78 | 9.93 | 52.30 | 60.25 |
| `lms-avail_rabbitmq.1.vrym7r1k8i20h5dlmvcemyw7s` | 67 | 51.01 | 235.87 | 353.46 | 232.71 | 326.90 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 67 | 2.09 | 6.00 | 11.16 | 343.58 | 349.90 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 67 | 3.29 | 8.16 | 47.18 | 350.71 | 357.30 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 67 | 2–2 | 2–2 |
| `lms-avail_books-command` | 67 | 2–2 | 2–2 |
| `lms-avail_books-query` | 67 | 2–2 | 2–2 |
| `lms-avail_gateway` | 67 | 2–2 | 2–2 |
| `lms-avail_lendings` | 67 | 2–2 | 2–2 |
| `lms-avail_mongo-books` | 67 | 0–1 | 0–1 |
| `lms-avail_postgres-books` | 67 | 1–1 | 1–1 |
| `lms-avail_postgres-lendings` | 67 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 67 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 67 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 67 | 1–1 | 1–1 |
| `lms-avail_readers` | 67 | 2–2 | 2–2 |
