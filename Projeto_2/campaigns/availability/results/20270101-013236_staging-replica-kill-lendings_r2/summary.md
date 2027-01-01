# Resumo de Execução — `20270101-013252_staging-replica-kill-lendings_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-replica-kill-lendings` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T01:32:52Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1296 | 13.96 | 4.94 | 63.53 | 70.30 | 501.31 | 0.077 | 99.923 | 99.92 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1295`, `4xx=0`, `5xx=1`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.923 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 93 | 92 | 98.925 | 1 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 1.5 | events.csv |
| TTR | 1.7 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T01:34:01.345Z` | `fault_injected` | docker kill of 1 of 2 replicas of lendings |
| `2027-01-01T01:34:02.846Z` | `fault_detected` | the gateway stopped using the dead replica of lendings |
| `2027-01-01T01:34:31.245Z` | `redundancy_restored` | 2 replicas of lendings in the gateway again |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.x9ne0b9nctwmqiptyjjea8bb0` | 45 | 4.73 | 11.14 | 12.97 | 338.67 | 343.90 |
| `lms-avail_authnusers.2.378f0cpak4m5ci1dwdq88wjp9` | 45 | 4.86 | 11.88 | 17.22 | 335.50 | 336.70 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 45 | 3.24 | 8.29 | 20.09 | 404.42 | 409.30 |
| `lms-avail_books-command.2.rv9p9nn2bhw4f69i1bmy46d3m` | 45 | 4.61 | 13.54 | 27.23 | 404.92 | 411.20 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 45 | 2.54 | 5.53 | 5.85 | 306.16 | 311.20 |
| `lms-avail_books-query.2.l293os7fsydttvct2qmcfzy0z` | 45 | 4.23 | 14.46 | 19.95 | 299.51 | 300.80 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 45 | 5.29 | 13.58 | 16.46 | 71.06 | 82.39 |
| `lms-avail_gateway.2.z8scqlbve7lqh7b68t4puapyu` | 45 | 5.46 | 13.28 | 28.26 | 42.22 | 55.32 |
| `lms-avail_lendings.1.zvpkhwf9hcmbjeiwbji6synq6` | 45 | 4.16 | 8.49 | 19.88 | 374.38 | 379.70 |
| `lms-avail_lendings.2.nbyc7iw0dz8dtj9ktadhvz1dc` | 15 | 8.15 | 12.08 | 17.09 | 340.38 | 342.50 |
| `lms-avail_lendings.2.zb377qrttq9n0894wioa6ac8f` | 27 | 43.80 | 102.43 | 103.32 | 257.60 | 303.20 |
| `lms-avail_mongo-books.1.rodauz0hblua42g75pu10vbfh` | 45 | 5.14 | 33.03 | 48.20 | 128.66 | 234.80 |
| `lms-avail_postgres-books.1.pbbogragzilpzbt5k4uyzyjqh` | 45 | 2.31 | 7.38 | 9.76 | 77.27 | 78.55 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 45 | 2.99 | 8.70 | 10.68 | 71.75 | 77.62 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 45 | 1.79 | 7.25 | 8.72 | 70.57 | 76.91 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 45 | 1.83 | 7.75 | 8.80 | 62.90 | 64.20 |
| `lms-avail_rabbitmq.1.izptn3e8yioo443n8t66p1sxq` | 45 | 24.98 | 246.39 | 334.39 | 165.88 | 226.60 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 45 | 2.55 | 5.72 | 9.78 | 352.45 | 354.50 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 45 | 4.45 | 9.63 | 10.62 | 346.12 | 347.80 |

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
