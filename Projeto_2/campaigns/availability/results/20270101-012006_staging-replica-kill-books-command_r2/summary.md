# Resumo de Execução — `20270101-012022_staging-replica-kill-books-command_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-replica-kill-books-command` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T01:20:22Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1367 | 13.97 | 5.67 | 64.90 | 72.01 | 455.20 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1367`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 98 | 98 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 1.0 | events.csv |
| TTR | n/a | sem falha observada |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T01:21:31.670Z` | `fault_injected` | docker kill of 1 of 2 replicas of books-command |
| `2027-01-01T01:21:32.655Z` | `fault_detected` | the gateway stopped using the dead replica of books-command |
| `2027-01-01T01:22:06.270Z` | `redundancy_restored` | 2 replicas of books-command in the gateway again |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.x9ne0b9nctwmqiptyjjea8bb0` | 47 | 5.40 | 13.29 | 19.26 | 333.69 | 335.00 |
| `lms-avail_authnusers.2.378f0cpak4m5ci1dwdq88wjp9` | 47 | 4.79 | 10.71 | 11.70 | 330.54 | 332.90 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 47 | 4.80 | 9.39 | 16.93 | 398.44 | 403.70 |
| `lms-avail_books-command.2.n9bx48ypnq3b30xo0xsv59889` | 15 | 6.18 | 12.34 | 19.76 | 377.85 | 379.50 |
| `lms-avail_books-command.2.rv9p9nn2bhw4f69i1bmy46d3m` | 29 | 43.01 | 102.47 | 102.69 | 316.54 | 374.70 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 47 | 3.73 | 6.82 | 20.83 | 304.46 | 322.50 |
| `lms-avail_books-query.2.l293os7fsydttvct2qmcfzy0z` | 47 | 5.20 | 12.27 | 17.84 | 291.10 | 293.50 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 47 | 5.00 | 11.47 | 20.66 | 68.57 | 79.95 |
| `lms-avail_gateway.2.z8scqlbve7lqh7b68t4puapyu` | 47 | 5.02 | 10.57 | 16.96 | 38.09 | 39.63 |
| `lms-avail_lendings.1.zvpkhwf9hcmbjeiwbji6synq6` | 47 | 3.67 | 7.76 | 10.46 | 359.39 | 365.20 |
| `lms-avail_lendings.2.4tgmzw55s9ttwxhpghv69c0qf` | 47 | 4.03 | 7.27 | 15.11 | 344.56 | 346.20 |
| `lms-avail_mongo-books.1.rodauz0hblua42g75pu10vbfh` | 47 | 6.26 | 46.24 | 76.08 | 127.13 | 129.80 |
| `lms-avail_postgres-books.1.pbbogragzilpzbt5k4uyzyjqh` | 47 | 2.45 | 7.03 | 7.64 | 72.27 | 77.84 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 47 | 2.51 | 8.04 | 11.93 | 79.48 | 80.55 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 47 | 1.86 | 6.61 | 7.14 | 70.41 | 77.61 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 47 | 1.55 | 6.41 | 8.65 | 63.75 | 64.92 |
| `lms-avail_rabbitmq.1.izptn3e8yioo443n8t66p1sxq` | 47 | 15.76 | 86.95 | 269.67 | 162.57 | 164.00 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 47 | 4.72 | 11.17 | 45.59 | 349.30 | 359.60 |
| `lms-avail_readers.2.ra0u2pozn5c43qkpfxoam4uub` | 47 | 4.42 | 16.13 | 20.19 | 348.91 | 363.30 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 47 | 2–2 | 2–2 |
| `lms-avail_books-command` | 47 | 1–2 | 2–2 |
| `lms-avail_books-query` | 47 | 2–2 | 2–2 |
| `lms-avail_gateway` | 47 | 2–2 | 2–2 |
| `lms-avail_lendings` | 47 | 2–2 | 2–2 |
| `lms-avail_mongo-books` | 47 | 1–1 | 1–1 |
| `lms-avail_postgres-books` | 47 | 1–1 | 1–1 |
| `lms-avail_postgres-lendings` | 47 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 47 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 47 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 47 | 1–1 | 1–1 |
| `lms-avail_readers` | 47 | 2–2 | 2–2 |
