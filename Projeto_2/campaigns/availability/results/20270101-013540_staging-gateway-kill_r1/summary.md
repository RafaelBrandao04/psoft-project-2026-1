# Resumo de Execução — `20270101-013556_staging-gateway-kill_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-gateway-kill` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T01:35:56Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1034 | 13.95 | 4.99 | 63.61 | 68.28 | 89.59 | 0.097 | 99.903 | 99.90 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1033`, `4xx=0`, `5xx=0`, `transporte/timeout=1`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.903 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 75 | 74 | 98.667 | 1 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 0.2 | primeira falha observada |
| TTR | 1.2 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T01:37:05.840Z` | `fault_injected` | docker kill of 1 of 2 Traefik instances |
| `2027-01-01T01:37:17.060Z` | `redundancy_restored` | 2 Traefik instance(s) with every replica UP |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.x9ne0b9nctwmqiptyjjea8bb0` | 36 | 4.91 | 9.66 | 10.50 | 339.99 | 343.30 |
| `lms-avail_authnusers.2.378f0cpak4m5ci1dwdq88wjp9` | 36 | 5.04 | 10.75 | 26.05 | 337.25 | 342.50 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 36 | 2.77 | 6.04 | 7.01 | 406.42 | 412.00 |
| `lms-avail_books-command.2.rv9p9nn2bhw4f69i1bmy46d3m` | 36 | 3.85 | 9.68 | 17.22 | 404.93 | 409.00 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 36 | 3.59 | 10.33 | 14.56 | 306.58 | 308.80 |
| `lms-avail_books-query.2.l293os7fsydttvct2qmcfzy0z` | 36 | 3.26 | 7.56 | 9.91 | 300.17 | 304.80 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 36 | 4.92 | 10.58 | 12.85 | 71.44 | 74.32 |
| `lms-avail_gateway.2.z8scqlbve7lqh7b68t4puapyu` | 15 | 4.46 | 11.12 | 11.90 | 44.77 | 45.59 |
| `lms-avail_gateway.2.zcq5iewtdbfy54t0a0na0uz87` | 18 | 3.60 | 11.45 | 13.18 | 26.25 | 29.27 |
| `lms-avail_lendings.1.zvpkhwf9hcmbjeiwbji6synq6` | 36 | 4.73 | 11.37 | 24.15 | 373.40 | 378.40 |
| `lms-avail_lendings.2.zb377qrttq9n0894wioa6ac8f` | 36 | 6.61 | 12.46 | 27.16 | 317.79 | 321.40 |
| `lms-avail_mongo-books.1.rodauz0hblua42g75pu10vbfh` | 36 | 6.41 | 42.45 | 47.03 | 123.80 | 232.00 |
| `lms-avail_postgres-books.1.pbbogragzilpzbt5k4uyzyjqh` | 36 | 2.28 | 7.42 | 9.72 | 71.61 | 73.07 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 36 | 2.64 | 7.41 | 13.30 | 72.85 | 76.23 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 36 | 1.72 | 6.74 | 7.80 | 65.70 | 66.86 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 36 | 1.63 | 6.69 | 6.98 | 58.80 | 63.68 |
| `lms-avail_rabbitmq.1.izptn3e8yioo443n8t66p1sxq` | 36 | 21.64 | 143.35 | 260.91 | 165.27 | 220.90 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 36 | 2.38 | 6.02 | 9.71 | 353.43 | 358.80 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 36 | 4.81 | 10.09 | 23.83 | 350.42 | 352.40 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 36 | 2–2 | 2–2 |
| `lms-avail_books-command` | 36 | 2–2 | 2–2 |
| `lms-avail_books-query` | 36 | 2–2 | 2–2 |
| `lms-avail_gateway` | 36 | 1–2 | 2–2 |
| `lms-avail_lendings` | 36 | 2–2 | 2–2 |
| `lms-avail_mongo-books` | 36 | 1–1 | 1–1 |
| `lms-avail_postgres-books` | 36 | 1–1 | 1–1 |
| `lms-avail_postgres-lendings` | 36 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 36 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 36 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 36 | 1–1 | 1–1 |
| `lms-avail_readers` | 36 | 2–2 | 2–2 |
