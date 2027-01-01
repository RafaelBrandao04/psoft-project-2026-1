# Resumo de Execução — `20270101-015225_staging-auth-down_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-auth-down` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T01:52:25Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1930 | 13.96 | 4.48 | 19.78 | 72.80 | 743.21 | 3.731 | 96.269 | 96.27 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1858`, `4xx=0`, `5xx=72`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 96.269 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 138 | 66 | 47.826 | 69 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 0.2 | primeira falha observada |
| TTR | 73.2 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T01:53:34.821Z` | `fault_injected` | all replicas of lms-authnusers killed and kept down for 40 s |
| `2027-01-01T01:54:15.300Z` | `dependency_returning` | authnusers started again (2 replica(s)) |
| `2027-01-01T01:54:49.806Z` | `dependency_back` | authnusers healthy |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.nj8rxqw9bdingspxq8jzi62gs` | 15 | 6.02 | 13.50 | 18.82 | 330.23 | 331.80 |
| `lms-avail_authnusers.1.wm4l9b14x9dnltzb4yzild87u` | 31 | 44.00 | 101.41 | 101.98 | 255.12 | 304.40 |
| `lms-avail_authnusers.2.ej67nae4zpa0pe2qfm6fphruz` | 15 | 6.07 | 11.51 | 12.71 | 340.67 | 345.10 |
| `lms-avail_authnusers.2.w6ei0qjgbddpor3q25brdq4px` | 31 | 45.91 | 102.22 | 102.60 | 258.24 | 302.30 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 66 | 2.93 | 6.84 | 15.45 | 412.25 | 414.50 |
| `lms-avail_books-command.2.rv9p9nn2bhw4f69i1bmy46d3m` | 66 | 3.13 | 7.27 | 23.48 | 414.86 | 419.30 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 66 | 2.75 | 5.60 | 15.71 | 308.15 | 313.00 |
| `lms-avail_books-query.2.l293os7fsydttvct2qmcfzy0z` | 66 | 2.85 | 5.60 | 14.99 | 305.23 | 306.50 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 66 | 4.69 | 10.04 | 21.36 | 74.55 | 78.75 |
| `lms-avail_gateway.2.oix03cjizabtsmznyxu0fnbd8` | 66 | 4.65 | 10.10 | 16.49 | 39.06 | 54.54 |
| `lms-avail_lendings.1.zvpkhwf9hcmbjeiwbji6synq6` | 66 | 3.24 | 7.44 | 23.39 | 370.78 | 374.00 |
| `lms-avail_lendings.2.zb377qrttq9n0894wioa6ac8f` | 66 | 4.07 | 8.47 | 10.74 | 347.36 | 353.50 |
| `lms-avail_mongo-books.1.rodauz0hblua42g75pu10vbfh` | 66 | 5.25 | 41.97 | 47.32 | 112.72 | 223.10 |
| `lms-avail_postgres-books.1.pbbogragzilpzbt5k4uyzyjqh` | 66 | 2.31 | 7.25 | 10.67 | 68.50 | 76.85 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 66 | 2.51 | 7.38 | 7.52 | 73.21 | 77.79 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 66 | 2.08 | 7.85 | 9.70 | 64.07 | 69.34 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 66 | 1.54 | 7.09 | 12.85 | 47.30 | 60.68 |
| `lms-avail_rabbitmq.1.vrym7r1k8i20h5dlmvcemyw7s` | 66 | 25.18 | 196.72 | 283.46 | 163.99 | 226.30 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 66 | 2.61 | 6.67 | 17.42 | 351.38 | 357.10 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 66 | 2.94 | 5.64 | 25.84 | 359.96 | 361.50 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 66 | 0–2 | 0–2 |
| `lms-avail_books-command` | 66 | 2–2 | 2–2 |
| `lms-avail_books-query` | 66 | 2–2 | 2–2 |
| `lms-avail_gateway` | 66 | 2–2 | 2–2 |
| `lms-avail_lendings` | 66 | 2–2 | 2–2 |
| `lms-avail_mongo-books` | 66 | 1–1 | 1–1 |
| `lms-avail_postgres-books` | 66 | 1–1 | 1–1 |
| `lms-avail_postgres-lendings` | 66 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 66 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 66 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 66 | 1–1 | 1–1 |
| `lms-avail_readers` | 66 | 2–2 | 2–2 |
