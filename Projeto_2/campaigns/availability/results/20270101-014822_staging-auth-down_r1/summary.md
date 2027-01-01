# Resumo de Execução — `20270101-014839_staging-auth-down_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-auth-down` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T01:48:39Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1902 | 13.98 | 4.41 | 21.15 | 72.55 | 1090.07 | 3.733 | 96.267 | 96.27 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1831`, `4xx=0`, `5xx=71`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 96.267 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 137 | 67 | 48.905 | 70 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 1.1 | primeira falha observada |
| TTR | 71.1 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T01:49:47.900Z` | `fault_injected` | all replicas of lms-authnusers killed and kept down for 40 s |
| `2027-01-01T01:50:27.907Z` | `dependency_returning` | authnusers started again (2 replica(s)) |
| `2027-01-01T01:51:01.182Z` | `dependency_back` | authnusers healthy |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.nj8rxqw9bdingspxq8jzi62gs` | 30 | 45.04 | 99.68 | 101.67 | 276.84 | 321.90 |
| `lms-avail_authnusers.1.x9ne0b9nctwmqiptyjjea8bb0` | 15 | 6.32 | 15.79 | 24.64 | 342.13 | 342.70 |
| `lms-avail_authnusers.2.378f0cpak4m5ci1dwdq88wjp9` | 15 | 7.70 | 26.63 | 37.45 | 337.67 | 338.20 |
| `lms-avail_authnusers.2.ej67nae4zpa0pe2qfm6fphruz` | 30 | 38.39 | 100.25 | 102.31 | 282.83 | 334.40 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 64 | 3.11 | 6.62 | 21.43 | 412.12 | 413.60 |
| `lms-avail_books-command.2.rv9p9nn2bhw4f69i1bmy46d3m` | 64 | 3.80 | 10.72 | 19.82 | 412.43 | 417.50 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 64 | 2.61 | 6.12 | 11.56 | 308.10 | 320.10 |
| `lms-avail_books-query.2.l293os7fsydttvct2qmcfzy0z` | 64 | 3.49 | 7.30 | 39.82 | 305.08 | 321.90 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 64 | 5.22 | 13.10 | 19.75 | 74.56 | 79.19 |
| `lms-avail_gateway.2.oix03cjizabtsmznyxu0fnbd8` | 64 | 4.38 | 11.32 | 12.07 | 37.59 | 53.04 |
| `lms-avail_lendings.1.zvpkhwf9hcmbjeiwbji6synq6` | 64 | 2.96 | 6.70 | 11.49 | 370.45 | 375.00 |
| `lms-avail_lendings.2.zb377qrttq9n0894wioa6ac8f` | 64 | 4.87 | 11.36 | 33.44 | 345.22 | 351.50 |
| `lms-avail_mongo-books.1.rodauz0hblua42g75pu10vbfh` | 64 | 5.66 | 46.58 | 52.48 | 115.95 | 225.20 |
| `lms-avail_postgres-books.1.pbbogragzilpzbt5k4uyzyjqh` | 64 | 2.09 | 7.16 | 11.18 | 70.51 | 72.62 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 64 | 2.78 | 7.70 | 9.38 | 73.52 | 78.33 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 64 | 1.83 | 6.74 | 9.08 | 64.33 | 67.73 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 64 | 1.76 | 6.86 | 8.31 | 47.32 | 61.73 |
| `lms-avail_rabbitmq.1.vrym7r1k8i20h5dlmvcemyw7s` | 64 | 27.54 | 257.65 | 281.88 | 160.42 | 221.70 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 64 | 2.40 | 5.29 | 12.73 | 350.90 | 356.30 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 64 | 2.50 | 5.69 | 7.84 | 359.03 | 360.20 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 64 | 0–2 | 0–2 |
| `lms-avail_books-command` | 64 | 2–2 | 2–2 |
| `lms-avail_books-query` | 64 | 2–2 | 2–2 |
| `lms-avail_gateway` | 64 | 2–2 | 2–2 |
| `lms-avail_lendings` | 64 | 2–2 | 2–2 |
| `lms-avail_mongo-books` | 64 | 1–1 | 1–1 |
| `lms-avail_postgres-books` | 64 | 1–1 | 1–1 |
| `lms-avail_postgres-lendings` | 64 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 64 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 64 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 64 | 1–1 | 1–1 |
| `lms-avail_readers` | 64 | 2–2 | 2–2 |
