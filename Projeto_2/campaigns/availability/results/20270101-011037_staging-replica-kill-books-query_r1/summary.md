# Resumo de Execução — `20270101-011100_staging-replica-kill-books-query_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-replica-kill-books-query` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T01:11:00Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1311 | 13.96 | 9.51 | 69.51 | 81.32 | 1009.21 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1311`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 94 | 94 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 1.0 | events.csv |
| TTR | n/a | sem falha observada |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T01:12:10.729Z` | `fault_injected` | docker kill of 1 of 2 replicas of books-query |
| `2027-01-01T01:12:11.720Z` | `fault_detected` | the gateway stopped using the dead replica of books-query |
| `2027-01-01T01:12:41.399Z` | `redundancy_restored` | 2 replicas of books-query in the gateway again |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.x9ne0b9nctwmqiptyjjea8bb0` | 45 | 5.98 | 14.04 | 22.40 | 326.08 | 333.40 |
| `lms-avail_authnusers.2.378f0cpak4m5ci1dwdq88wjp9` | 45 | 7.32 | 17.44 | 26.17 | 321.82 | 324.80 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 45 | 6.36 | 10.46 | 21.33 | 381.42 | 390.50 |
| `lms-avail_books-command.2.leg4zwdayc2fyq8ppg449n2in` | 45 | 6.12 | 11.74 | 16.47 | 376.26 | 384.90 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 45 | 9.84 | 18.50 | 39.33 | 288.79 | 295.30 |
| `lms-avail_books-query.2.kocnft7d8volf1agbobhjm5fo` | 27 | 45.45 | 100.59 | 103.09 | 253.30 | 294.50 |
| `lms-avail_books-query.2.uu530va3th7b3kwegfw34lky8` | 15 | 7.54 | 12.63 | 12.65 | 281.23 | 283.40 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 45 | 5.63 | 11.58 | 37.88 | 64.71 | 76.32 |
| `lms-avail_gateway.2.z8scqlbve7lqh7b68t4puapyu` | 45 | 5.82 | 11.45 | 35.72 | 35.16 | 37.34 |
| `lms-avail_lendings.1.zvpkhwf9hcmbjeiwbji6synq6` | 45 | 8.23 | 17.64 | 29.56 | 347.64 | 352.40 |
| `lms-avail_lendings.2.4tgmzw55s9ttwxhpghv69c0qf` | 45 | 7.84 | 13.74 | 17.78 | 331.25 | 335.30 |
| `lms-avail_mongo-books.1.rodauz0hblua42g75pu10vbfh` | 45 | 7.37 | 45.42 | 99.25 | 151.27 | 262.80 |
| `lms-avail_postgres-books.1.pbbogragzilpzbt5k4uyzyjqh` | 45 | 2.52 | 7.92 | 8.61 | 74.83 | 75.85 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 45 | 2.81 | 7.97 | 8.65 | 75.90 | 76.95 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 45 | 1.98 | 7.51 | 11.62 | 69.88 | 70.95 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 45 | 1.25 | 6.75 | 7.26 | 64.60 | 65.24 |
| `lms-avail_rabbitmq.1.izptn3e8yioo443n8t66p1sxq` | 45 | 22.09 | 211.78 | 321.95 | 161.19 | 223.30 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 45 | 6.11 | 10.84 | 20.17 | 331.87 | 337.20 |
| `lms-avail_readers.2.ra0u2pozn5c43qkpfxoam4uub` | 45 | 5.94 | 12.73 | 16.20 | 332.38 | 335.80 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 45 | 2–2 | 2–2 |
| `lms-avail_books-command` | 45 | 2–2 | 2–2 |
| `lms-avail_books-query` | 45 | 1–2 | 2–2 |
| `lms-avail_gateway` | 45 | 2–2 | 2–2 |
| `lms-avail_lendings` | 45 | 2–2 | 2–2 |
| `lms-avail_mongo-books` | 45 | 1–1 | 1–1 |
| `lms-avail_postgres-books` | 45 | 1–1 | 1–1 |
| `lms-avail_postgres-lendings` | 45 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 45 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 45 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 45 | 1–1 | 1–1 |
| `lms-avail_readers` | 45 | 2–2 | 2–2 |
