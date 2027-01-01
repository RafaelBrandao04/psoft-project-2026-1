# Resumo de Execução — `20270101-011407_staging-replica-kill-books-query_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-replica-kill-books-query` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T01:14:07Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1302 | 13.95 | 7.58 | 66.86 | 110.99 | 1007.05 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1302`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 94 | 94 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.0 | events.csv |
| TTR | n/a | sem falha observada |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T01:15:15.967Z` | `fault_injected` | docker kill of 1 of 2 replicas of books-query |
| `2027-01-01T01:15:17.996Z` | `fault_detected` | the gateway stopped using the dead replica of books-query |
| `2027-01-01T01:15:46.318Z` | `redundancy_restored` | 2 replicas of books-query in the gateway again |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.x9ne0b9nctwmqiptyjjea8bb0` | 45 | 5.89 | 12.65 | 19.95 | 330.02 | 332.10 |
| `lms-avail_authnusers.2.378f0cpak4m5ci1dwdq88wjp9` | 45 | 5.79 | 13.70 | 21.34 | 326.20 | 329.00 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 45 | 4.80 | 10.31 | 11.48 | 390.34 | 392.90 |
| `lms-avail_books-command.2.leg4zwdayc2fyq8ppg449n2in` | 45 | 4.61 | 10.41 | 12.84 | 384.86 | 387.40 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 45 | 6.48 | 12.22 | 24.33 | 298.66 | 303.30 |
| `lms-avail_books-query.2.kocnft7d8volf1agbobhjm5fo` | 15 | 6.75 | 11.91 | 12.30 | 302.66 | 304.40 |
| `lms-avail_books-query.2.l293os7fsydttvct2qmcfzy0z` | 27 | 40.63 | 100.74 | 101.62 | 236.94 | 283.90 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 45 | 4.97 | 10.34 | 13.85 | 67.96 | 71.96 |
| `lms-avail_gateway.2.z8scqlbve7lqh7b68t4puapyu` | 45 | 4.92 | 10.82 | 15.70 | 37.95 | 42.20 |
| `lms-avail_lendings.1.zvpkhwf9hcmbjeiwbji6synq6` | 45 | 6.48 | 14.55 | 27.86 | 359.47 | 372.10 |
| `lms-avail_lendings.2.4tgmzw55s9ttwxhpghv69c0qf` | 45 | 7.49 | 21.24 | 39.66 | 341.04 | 344.40 |
| `lms-avail_mongo-books.1.rodauz0hblua42g75pu10vbfh` | 45 | 6.51 | 47.97 | 66.43 | 146.71 | 147.60 |
| `lms-avail_postgres-books.1.pbbogragzilpzbt5k4uyzyjqh` | 45 | 2.09 | 7.57 | 8.31 | 76.07 | 79.50 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 45 | 2.67 | 7.44 | 8.10 | 77.61 | 82.86 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 45 | 2.01 | 7.20 | 9.60 | 70.22 | 70.81 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 45 | 1.43 | 6.95 | 7.43 | 64.78 | 69.68 |
| `lms-avail_rabbitmq.1.izptn3e8yioo443n8t66p1sxq` | 45 | 30.38 | 267.21 | 325.20 | 160.83 | 162.70 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 45 | 5.42 | 11.87 | 18.40 | 340.09 | 342.30 |
| `lms-avail_readers.2.ra0u2pozn5c43qkpfxoam4uub` | 45 | 4.91 | 12.31 | 17.97 | 340.65 | 342.80 |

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
