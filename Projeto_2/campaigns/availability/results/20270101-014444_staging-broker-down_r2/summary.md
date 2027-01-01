# Resumo de Execução — `20270101-014501_staging-broker-down_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-broker-down` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T01:45:01Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1785 | 14.00 | 4.51 | 63.02 | 68.71 | 99.89 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1785`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 128 | 128 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | n/a | sem falha observada |
| TTR | n/a | sem falha observada |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T01:46:10.822Z` | `fault_injected` | RabbitMQ killed and kept down for 40 s |
| `2027-01-01T01:46:16.432Z` | `saga_requested` | RF1 consolidation accepted without broker: HTTP 202 |
| `2027-01-01T01:46:51.063Z` | `dependency_returning` | rabbitmq started again (1 replica(s)) |
| `2027-01-01T01:47:03.039Z` | `dependency_back` | rabbitmq healthy |
| `2027-01-01T01:47:14.369Z` | `saga_finished` | RF1 consolidation COMPLETED |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.x9ne0b9nctwmqiptyjjea8bb0` | 61 | 4.93 | 10.07 | 23.21 | 342.23 | 347.50 |
| `lms-avail_authnusers.2.378f0cpak4m5ci1dwdq88wjp9` | 61 | 5.60 | 10.99 | 26.59 | 337.98 | 343.60 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 61 | 3.12 | 6.27 | 46.15 | 410.71 | 415.50 |
| `lms-avail_books-command.2.rv9p9nn2bhw4f69i1bmy46d3m` | 61 | 5.58 | 23.31 | 79.10 | 410.03 | 418.20 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 61 | 2.63 | 6.13 | 20.89 | 307.33 | 308.40 |
| `lms-avail_books-query.2.l293os7fsydttvct2qmcfzy0z` | 61 | 3.17 | 6.55 | 19.17 | 303.72 | 309.90 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 61 | 4.45 | 10.56 | 14.48 | 75.06 | 76.79 |
| `lms-avail_gateway.2.oix03cjizabtsmznyxu0fnbd8` | 61 | 4.18 | 11.50 | 14.09 | 33.66 | 39.13 |
| `lms-avail_lendings.1.zvpkhwf9hcmbjeiwbji6synq6` | 61 | 3.03 | 5.94 | 26.40 | 369.73 | 371.20 |
| `lms-avail_lendings.2.zb377qrttq9n0894wioa6ac8f` | 61 | 4.81 | 12.31 | 21.19 | 341.56 | 343.40 |
| `lms-avail_mongo-books.1.rodauz0hblua42g75pu10vbfh` | 61 | 5.17 | 41.78 | 50.04 | 114.40 | 222.10 |
| `lms-avail_postgres-books.1.pbbogragzilpzbt5k4uyzyjqh` | 61 | 2.11 | 7.08 | 14.61 | 70.22 | 71.47 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 61 | 2.60 | 7.57 | 17.57 | 72.92 | 77.23 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 61 | 1.96 | 6.62 | 7.52 | 64.10 | 64.95 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 61 | 1.67 | 6.60 | 7.42 | 57.13 | 62.86 |
| `lms-avail_rabbitmq.1.pbmnsnphsn752b90ewjxu4l9n` | 16 | 49.49 | 244.21 | 386.70 | 176.15 | 288.00 |
| `lms-avail_rabbitmq.1.vrym7r1k8i20h5dlmvcemyw7s` | 26 | 52.43 | 257.32 | 308.78 | 158.43 | 204.80 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 61 | 2.03 | 5.65 | 11.43 | 351.04 | 352.10 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 61 | 3.47 | 6.66 | 45.29 | 358.38 | 363.70 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 61 | 2–2 | 2–2 |
| `lms-avail_books-command` | 61 | 2–2 | 2–2 |
| `lms-avail_books-query` | 61 | 2–2 | 2–2 |
| `lms-avail_gateway` | 61 | 2–2 | 2–2 |
| `lms-avail_lendings` | 61 | 2–2 | 2–2 |
| `lms-avail_mongo-books` | 61 | 1–1 | 1–1 |
| `lms-avail_postgres-books` | 61 | 1–1 | 1–1 |
| `lms-avail_postgres-lendings` | 61 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 61 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 61 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 61 | 0–1 | 0–1 |
| `lms-avail_readers` | 61 | 2–2 | 2–2 |
