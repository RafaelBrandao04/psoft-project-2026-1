# Resumo de Execução — `20270101-012640_staging-replica-kill-readers_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-replica-kill-readers` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T01:26:40Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1316 | 13.94 | 5.19 | 64.18 | 68.22 | 163.05 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1316`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 95 | 95 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 0.5 | events.csv |
| TTR | n/a | sem falha observada |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T01:27:49.989Z` | `fault_injected` | docker kill of 1 of 2 replicas of readers |
| `2027-01-01T01:27:50.527Z` | `fault_detected` | the gateway stopped using the dead replica of readers |
| `2027-01-01T01:28:21.426Z` | `redundancy_restored` | 2 replicas of readers in the gateway again |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.x9ne0b9nctwmqiptyjjea8bb0` | 46 | 4.89 | 10.20 | 12.64 | 337.05 | 340.80 |
| `lms-avail_authnusers.2.378f0cpak4m5ci1dwdq88wjp9` | 46 | 4.88 | 11.99 | 12.78 | 333.69 | 338.90 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 46 | 4.31 | 8.98 | 34.57 | 402.37 | 403.80 |
| `lms-avail_books-command.2.rv9p9nn2bhw4f69i1bmy46d3m` | 46 | 4.12 | 10.30 | 12.25 | 396.03 | 402.20 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 46 | 3.43 | 7.92 | 14.76 | 305.09 | 306.20 |
| `lms-avail_books-query.2.l293os7fsydttvct2qmcfzy0z` | 46 | 4.29 | 13.23 | 18.90 | 298.91 | 317.80 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 46 | 4.75 | 10.93 | 11.61 | 70.37 | 78.60 |
| `lms-avail_gateway.2.z8scqlbve7lqh7b68t4puapyu` | 46 | 4.60 | 10.86 | 12.45 | 39.57 | 41.61 |
| `lms-avail_lendings.1.zvpkhwf9hcmbjeiwbji6synq6` | 46 | 4.00 | 8.02 | 25.10 | 360.15 | 364.60 |
| `lms-avail_lendings.2.4tgmzw55s9ttwxhpghv69c0qf` | 46 | 3.73 | 7.08 | 29.31 | 348.09 | 352.50 |
| `lms-avail_mongo-books.1.rodauz0hblua42g75pu10vbfh` | 46 | 5.46 | 44.25 | 49.61 | 130.19 | 242.40 |
| `lms-avail_postgres-books.1.pbbogragzilpzbt5k4uyzyjqh` | 46 | 2.23 | 7.33 | 7.95 | 76.29 | 77.32 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 46 | 2.52 | 8.21 | 8.89 | 77.85 | 79.00 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 46 | 1.77 | 7.01 | 9.06 | 66.68 | 70.85 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 46 | 1.58 | 7.21 | 8.06 | 63.24 | 64.97 |
| `lms-avail_rabbitmq.1.izptn3e8yioo443n8t66p1sxq` | 46 | 25.50 | 217.14 | 273.50 | 168.02 | 228.70 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 46 | 3.56 | 6.83 | 15.58 | 351.68 | 352.50 |
| `lms-avail_readers.2.hw6uj1duajp6hxnhchjq63pkb` | 15 | 4.95 | 8.04 | 10.74 | 344.12 | 346.20 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 28 | 44.75 | 100.99 | 103.02 | 273.93 | 323.30 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 46 | 2–2 | 2–2 |
| `lms-avail_books-command` | 46 | 2–2 | 2–2 |
| `lms-avail_books-query` | 46 | 2–2 | 2–2 |
| `lms-avail_gateway` | 46 | 2–2 | 2–2 |
| `lms-avail_lendings` | 46 | 2–2 | 2–2 |
| `lms-avail_mongo-books` | 46 | 1–1 | 1–1 |
| `lms-avail_postgres-books` | 46 | 1–1 | 1–1 |
| `lms-avail_postgres-lendings` | 46 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 46 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 46 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 46 | 1–1 | 1–1 |
| `lms-avail_readers` | 46 | 1–2 | 2–2 |
