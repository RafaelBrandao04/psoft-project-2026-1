# Resumo de Execução — `20270101-014126_staging-broker-down_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-broker-down` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T01:41:26Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1722 | 13.96 | 4.84 | 63.31 | 67.92 | 224.25 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1722`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 124 | 124 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | n/a | sem falha observada |
| TTR | n/a | sem falha observada |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T01:42:36.292Z` | `fault_injected` | RabbitMQ killed and kept down for 40 s |
| `2027-01-01T01:42:41.859Z` | `saga_requested` | RF1 consolidation accepted without broker: HTTP 202 |
| `2027-01-01T01:43:16.524Z` | `dependency_returning` | rabbitmq started again (1 replica(s)) |
| `2027-01-01T01:43:34.702Z` | `dependency_back` | rabbitmq healthy |
| `2027-01-01T01:43:36.265Z` | `saga_finished` | RF1 consolidation COMPLETED |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.x9ne0b9nctwmqiptyjjea8bb0` | 59 | 5.64 | 10.69 | 43.00 | 341.20 | 347.40 |
| `lms-avail_authnusers.2.378f0cpak4m5ci1dwdq88wjp9` | 59 | 4.98 | 11.79 | 20.87 | 337.59 | 342.50 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 59 | 5.54 | 12.84 | 98.92 | 408.93 | 428.40 |
| `lms-avail_books-command.2.rv9p9nn2bhw4f69i1bmy46d3m` | 59 | 4.78 | 19.22 | 41.53 | 406.60 | 410.30 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 59 | 3.99 | 8.33 | 40.54 | 307.58 | 334.60 |
| `lms-avail_books-query.2.l293os7fsydttvct2qmcfzy0z` | 59 | 3.68 | 11.81 | 21.70 | 302.88 | 305.00 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 59 | 4.54 | 10.62 | 11.74 | 75.14 | 80.48 |
| `lms-avail_gateway.2.oix03cjizabtsmznyxu0fnbd8` | 59 | 4.27 | 9.40 | 11.13 | 30.65 | 32.69 |
| `lms-avail_lendings.1.zvpkhwf9hcmbjeiwbji6synq6` | 59 | 4.95 | 16.47 | 45.06 | 370.62 | 375.50 |
| `lms-avail_lendings.2.zb377qrttq9n0894wioa6ac8f` | 59 | 5.27 | 11.31 | 16.33 | 338.59 | 344.80 |
| `lms-avail_mongo-books.1.rodauz0hblua42g75pu10vbfh` | 59 | 4.73 | 22.74 | 63.52 | 110.23 | 218.30 |
| `lms-avail_postgres-books.1.pbbogragzilpzbt5k4uyzyjqh` | 59 | 2.26 | 7.19 | 11.77 | 70.91 | 76.51 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 59 | 2.56 | 7.18 | 14.91 | 73.49 | 79.33 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 59 | 1.70 | 6.52 | 7.03 | 65.04 | 66.06 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 59 | 1.71 | 6.61 | 6.81 | 57.66 | 67.01 |
| `lms-avail_rabbitmq.1.izptn3e8yioo443n8t66p1sxq` | 15 | 41.54 | 258.95 | 258.99 | 168.25 | 221.90 |
| `lms-avail_rabbitmq.1.pbmnsnphsn752b90ewjxu4l9n` | 24 | 59.02 | 205.36 | 373.21 | 166.64 | 226.40 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 59 | 2.97 | 8.99 | 19.64 | 353.06 | 354.70 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 59 | 5.01 | 19.39 | 32.76 | 358.31 | 368.40 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 59 | 2–2 | 2–2 |
| `lms-avail_books-command` | 59 | 2–2 | 2–2 |
| `lms-avail_books-query` | 59 | 2–2 | 2–2 |
| `lms-avail_gateway` | 59 | 2–2 | 2–2 |
| `lms-avail_lendings` | 59 | 2–2 | 2–2 |
| `lms-avail_mongo-books` | 59 | 1–1 | 1–1 |
| `lms-avail_postgres-books` | 59 | 1–1 | 1–1 |
| `lms-avail_postgres-lendings` | 59 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 59 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 59 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 59 | 0–1 | 0–1 |
| `lms-avail_readers` | 59 | 2–2 | 2–2 |
