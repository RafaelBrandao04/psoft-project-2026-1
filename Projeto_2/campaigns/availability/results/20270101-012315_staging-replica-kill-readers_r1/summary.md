# Resumo de Execução — `20270101-012331_staging-replica-kill-readers_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-replica-kill-readers` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T01:23:31Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1371 | 13.96 | 5.38 | 64.92 | 69.95 | 501.13 | 0.073 | 99.927 | 99.93 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1370`, `4xx=0`, `5xx=1`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.927 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 99 | 98 | 98.990 | 1 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 1.5 | events.csv |
| TTR | 1.8 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T01:24:41.171Z` | `fault_injected` | docker kill of 1 of 2 replicas of readers |
| `2027-01-01T01:24:42.698Z` | `fault_detected` | the gateway stopped using the dead replica of readers |
| `2027-01-01T01:25:16.335Z` | `redundancy_restored` | 2 replicas of readers in the gateway again |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.x9ne0b9nctwmqiptyjjea8bb0` | 47 | 4.93 | 10.90 | 14.46 | 335.35 | 336.50 |
| `lms-avail_authnusers.2.378f0cpak4m5ci1dwdq88wjp9` | 47 | 5.10 | 11.29 | 16.95 | 332.06 | 337.70 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 47 | 3.66 | 6.37 | 21.86 | 400.61 | 405.10 |
| `lms-avail_books-command.2.rv9p9nn2bhw4f69i1bmy46d3m` | 47 | 5.15 | 9.58 | 11.80 | 387.49 | 394.90 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 47 | 3.50 | 6.86 | 15.20 | 304.40 | 307.50 |
| `lms-avail_books-query.2.l293os7fsydttvct2qmcfzy0z` | 47 | 4.97 | 10.51 | 24.84 | 295.64 | 297.40 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 47 | 5.20 | 13.67 | 22.59 | 71.21 | 86.44 |
| `lms-avail_gateway.2.z8scqlbve7lqh7b68t4puapyu` | 47 | 4.86 | 12.44 | 19.06 | 38.42 | 40.20 |
| `lms-avail_lendings.1.zvpkhwf9hcmbjeiwbji6synq6` | 47 | 4.41 | 10.75 | 24.86 | 360.27 | 364.70 |
| `lms-avail_lendings.2.4tgmzw55s9ttwxhpghv69c0qf` | 47 | 6.19 | 19.99 | 57.64 | 347.07 | 353.50 |
| `lms-avail_mongo-books.1.rodauz0hblua42g75pu10vbfh` | 47 | 4.92 | 32.96 | 47.78 | 132.56 | 238.00 |
| `lms-avail_postgres-books.1.pbbogragzilpzbt5k4uyzyjqh` | 47 | 2.35 | 7.63 | 10.45 | 76.17 | 77.57 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 47 | 2.40 | 7.38 | 8.14 | 78.99 | 80.31 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 47 | 1.89 | 7.03 | 8.05 | 67.17 | 71.26 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 47 | 1.67 | 6.53 | 7.30 | 63.77 | 71.34 |
| `lms-avail_rabbitmq.1.izptn3e8yioo443n8t66p1sxq` | 47 | 28.98 | 211.93 | 276.69 | 166.38 | 225.60 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 47 | 4.25 | 10.26 | 17.89 | 351.15 | 352.20 |
| `lms-avail_readers.2.hw6uj1duajp6hxnhchjq63pkb` | 29 | 44.96 | 102.86 | 104.81 | 280.83 | 333.50 |
| `lms-avail_readers.2.ra0u2pozn5c43qkpfxoam4uub` | 15 | 4.13 | 9.95 | 9.99 | 350.84 | 351.30 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 47 | 2–2 | 2–2 |
| `lms-avail_books-command` | 47 | 2–2 | 2–2 |
| `lms-avail_books-query` | 47 | 2–2 | 2–2 |
| `lms-avail_gateway` | 47 | 2–2 | 2–2 |
| `lms-avail_lendings` | 47 | 2–2 | 2–2 |
| `lms-avail_mongo-books` | 47 | 1–1 | 1–1 |
| `lms-avail_postgres-books` | 47 | 1–1 | 1–1 |
| `lms-avail_postgres-lendings` | 47 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 47 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 47 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 47 | 1–1 | 1–1 |
| `lms-avail_readers` | 47 | 1–2 | 2–2 |
