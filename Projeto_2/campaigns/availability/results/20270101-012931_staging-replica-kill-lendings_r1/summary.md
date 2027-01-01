# Resumo de Execução — `20270101-012948_staging-replica-kill-lendings_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-replica-kill-lendings` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T01:29:48Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1295 | 13.99 | 5.13 | 64.26 | 70.20 | 501.06 | 0.077 | 99.923 | 99.92 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1294`, `4xx=0`, `5xx=1`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.923 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 93 | 92 | 98.925 | 1 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 1.2 | events.csv |
| TTR | 1.4 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T01:30:56.621Z` | `fault_injected` | docker kill of 1 of 2 replicas of lendings |
| `2027-01-01T01:30:57.862Z` | `fault_detected` | the gateway stopped using the dead replica of lendings |
| `2027-01-01T01:31:26.403Z` | `redundancy_restored` | 2 replicas of lendings in the gateway again |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.x9ne0b9nctwmqiptyjjea8bb0` | 45 | 5.14 | 10.28 | 20.59 | 338.03 | 343.20 |
| `lms-avail_authnusers.2.378f0cpak4m5ci1dwdq88wjp9` | 45 | 4.69 | 10.25 | 14.95 | 334.50 | 335.60 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 45 | 2.94 | 6.59 | 14.06 | 403.48 | 408.50 |
| `lms-avail_books-command.2.rv9p9nn2bhw4f69i1bmy46d3m` | 45 | 5.19 | 8.64 | 33.72 | 401.73 | 407.10 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 45 | 3.00 | 6.30 | 8.98 | 306.10 | 310.80 |
| `lms-avail_books-query.2.l293os7fsydttvct2qmcfzy0z` | 45 | 3.26 | 6.24 | 12.01 | 299.44 | 304.70 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 45 | 4.59 | 11.59 | 13.62 | 71.16 | 76.42 |
| `lms-avail_gateway.2.z8scqlbve7lqh7b68t4puapyu` | 45 | 4.37 | 11.18 | 14.88 | 41.39 | 43.77 |
| `lms-avail_lendings.1.zvpkhwf9hcmbjeiwbji6synq6` | 45 | 4.04 | 7.30 | 16.13 | 367.43 | 378.50 |
| `lms-avail_lendings.2.4tgmzw55s9ttwxhpghv69c0qf` | 15 | 3.17 | 5.80 | 6.49 | 348.94 | 349.70 |
| `lms-avail_lendings.2.nbyc7iw0dz8dtj9ktadhvz1dc` | 27 | 44.27 | 101.56 | 104.12 | 276.08 | 321.80 |
| `lms-avail_mongo-books.1.rodauz0hblua42g75pu10vbfh` | 45 | 5.34 | 31.07 | 55.22 | 131.56 | 236.10 |
| `lms-avail_postgres-books.1.pbbogragzilpzbt5k4uyzyjqh` | 45 | 2.18 | 6.93 | 8.56 | 76.43 | 77.48 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 45 | 2.62 | 8.06 | 8.40 | 74.25 | 83.15 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 45 | 1.87 | 7.04 | 7.40 | 70.05 | 71.56 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 45 | 1.62 | 7.14 | 8.99 | 63.30 | 70.29 |
| `lms-avail_rabbitmq.1.izptn3e8yioo443n8t66p1sxq` | 45 | 26.40 | 245.96 | 280.05 | 167.12 | 224.20 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 45 | 4.40 | 22.89 | 32.97 | 352.27 | 353.20 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 45 | 5.32 | 8.48 | 20.69 | 338.13 | 343.10 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 45 | 2–2 | 2–2 |
| `lms-avail_books-command` | 45 | 2–2 | 2–2 |
| `lms-avail_books-query` | 45 | 2–2 | 2–2 |
| `lms-avail_gateway` | 45 | 2–2 | 2–2 |
| `lms-avail_lendings` | 45 | 1–2 | 2–2 |
| `lms-avail_mongo-books` | 45 | 1–1 | 1–1 |
| `lms-avail_postgres-books` | 45 | 1–1 | 1–1 |
| `lms-avail_postgres-lendings` | 45 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 45 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 45 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 45 | 1–1 | 1–1 |
| `lms-avail_readers` | 45 | 2–2 | 2–2 |
