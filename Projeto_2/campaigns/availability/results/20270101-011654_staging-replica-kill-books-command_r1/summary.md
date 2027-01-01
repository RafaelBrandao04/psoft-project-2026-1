# Resumo de Execução — `20270101-011711_staging-replica-kill-books-command_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-replica-kill-books-command` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T01:17:11Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1383 | 13.97 | 6.60 | 66.26 | 74.82 | 500.84 | 0.072 | 99.928 | 99.93 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1382`, `4xx=0`, `5xx=1`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.928 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 100 | 99 | 99.000 | 1 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.3 | events.csv |
| TTR | 2.6 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T01:18:20.354Z` | `fault_injected` | docker kill of 1 of 2 replicas of books-command |
| `2027-01-01T01:18:22.621Z` | `fault_detected` | the gateway stopped using the dead replica of books-command |
| `2027-01-01T01:18:56.309Z` | `redundancy_restored` | 2 replicas of books-command in the gateway again |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.x9ne0b9nctwmqiptyjjea8bb0` | 48 | 5.46 | 11.25 | 13.46 | 332.74 | 334.70 |
| `lms-avail_authnusers.2.378f0cpak4m5ci1dwdq88wjp9` | 48 | 5.67 | 11.04 | 20.28 | 329.01 | 330.70 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 48 | 6.79 | 22.57 | 27.62 | 397.06 | 407.30 |
| `lms-avail_books-command.2.leg4zwdayc2fyq8ppg449n2in` | 15 | 8.46 | 23.47 | 28.34 | 389.86 | 394.70 |
| `lms-avail_books-command.2.n9bx48ypnq3b30xo0xsv59889` | 30 | 43.24 | 101.33 | 103.82 | 311.97 | 365.90 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 48 | 4.13 | 7.02 | 21.78 | 302.17 | 303.80 |
| `lms-avail_books-query.2.l293os7fsydttvct2qmcfzy0z` | 48 | 7.10 | 12.34 | 24.58 | 281.96 | 286.60 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 48 | 5.12 | 11.88 | 14.20 | 68.41 | 74.04 |
| `lms-avail_gateway.2.z8scqlbve7lqh7b68t4puapyu` | 48 | 4.72 | 11.32 | 15.02 | 38.04 | 50.65 |
| `lms-avail_lendings.1.zvpkhwf9hcmbjeiwbji6synq6` | 48 | 5.56 | 14.57 | 32.48 | 361.89 | 368.80 |
| `lms-avail_lendings.2.4tgmzw55s9ttwxhpghv69c0qf` | 48 | 5.70 | 19.28 | 31.44 | 344.27 | 347.60 |
| `lms-avail_mongo-books.1.rodauz0hblua42g75pu10vbfh` | 48 | 5.90 | 44.62 | 54.38 | 138.30 | 215.30 |
| `lms-avail_postgres-books.1.pbbogragzilpzbt5k4uyzyjqh` | 48 | 2.80 | 7.75 | 8.96 | 73.28 | 83.62 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 48 | 2.69 | 7.79 | 8.86 | 78.82 | 87.86 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 48 | 2.12 | 7.26 | 7.76 | 70.42 | 72.50 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 48 | 1.32 | 6.33 | 6.76 | 64.55 | 65.48 |
| `lms-avail_rabbitmq.1.izptn3e8yioo443n8t66p1sxq` | 48 | 23.72 | 197.85 | 278.67 | 165.90 | 225.30 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 48 | 3.66 | 7.42 | 9.20 | 345.41 | 347.50 |
| `lms-avail_readers.2.ra0u2pozn5c43qkpfxoam4uub` | 48 | 4.67 | 10.17 | 15.22 | 345.89 | 348.50 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 48 | 2–2 | 2–2 |
| `lms-avail_books-command` | 48 | 1–2 | 2–2 |
| `lms-avail_books-query` | 48 | 2–2 | 2–2 |
| `lms-avail_gateway` | 48 | 2–2 | 2–2 |
| `lms-avail_lendings` | 48 | 2–2 | 2–2 |
| `lms-avail_mongo-books` | 48 | 1–1 | 1–1 |
| `lms-avail_postgres-books` | 48 | 1–1 | 1–1 |
| `lms-avail_postgres-lendings` | 48 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 48 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 48 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 48 | 1–1 | 1–1 |
| `lms-avail_readers` | 48 | 2–2 | 2–2 |
