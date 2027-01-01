# Resumo de Execução — `20270101-013842_staging-gateway-kill_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-gateway-kill` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T01:38:42Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1035 | 13.95 | 4.78 | 62.98 | 65.84 | 108.56 | 0.097 | 99.903 | 99.90 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1034`, `4xx=0`, `5xx=0`, `transporte/timeout=1`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.903 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 75 | 74 | 98.667 | 1 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 0.0 | primeira falha observada |
| TTR | 1.0 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T01:39:50.986Z` | `fault_injected` | docker kill of 1 of 2 Traefik instances |
| `2027-01-01T01:40:02.227Z` | `redundancy_restored` | 2 Traefik instance(s) with every replica UP |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.x9ne0b9nctwmqiptyjjea8bb0` | 36 | 5.28 | 11.45 | 23.93 | 340.23 | 341.70 |
| `lms-avail_authnusers.2.378f0cpak4m5ci1dwdq88wjp9` | 36 | 5.51 | 10.54 | 32.53 | 337.54 | 346.80 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 36 | 2.73 | 5.99 | 8.68 | 407.01 | 412.50 |
| `lms-avail_books-command.2.rv9p9nn2bhw4f69i1bmy46d3m` | 36 | 2.90 | 6.23 | 12.95 | 404.88 | 405.80 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 36 | 2.69 | 5.38 | 8.15 | 306.83 | 312.30 |
| `lms-avail_books-query.2.l293os7fsydttvct2qmcfzy0z` | 36 | 3.06 | 6.13 | 9.91 | 302.98 | 307.80 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 36 | 4.88 | 12.67 | 13.38 | 76.37 | 79.30 |
| `lms-avail_gateway.2.oix03cjizabtsmznyxu0fnbd8` | 18 | 3.98 | 11.49 | 22.06 | 23.77 | 28.12 |
| `lms-avail_gateway.2.zcq5iewtdbfy54t0a0na0uz87` | 15 | 4.79 | 10.19 | 10.78 | 34.01 | 35.49 |
| `lms-avail_lendings.1.zvpkhwf9hcmbjeiwbji6synq6` | 36 | 2.91 | 6.61 | 7.56 | 372.19 | 373.00 |
| `lms-avail_lendings.2.zb377qrttq9n0894wioa6ac8f` | 36 | 4.90 | 9.64 | 11.74 | 333.43 | 338.80 |
| `lms-avail_mongo-books.1.rodauz0hblua42g75pu10vbfh` | 36 | 4.53 | 22.16 | 47.51 | 117.06 | 192.90 |
| `lms-avail_postgres-books.1.pbbogragzilpzbt5k4uyzyjqh` | 36 | 2.16 | 7.07 | 8.33 | 71.14 | 72.32 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 36 | 2.52 | 7.53 | 7.72 | 73.32 | 74.05 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 36 | 1.80 | 6.94 | 7.36 | 65.93 | 73.38 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 36 | 1.75 | 6.75 | 7.68 | 58.35 | 61.96 |
| `lms-avail_rabbitmq.1.izptn3e8yioo443n8t66p1sxq` | 36 | 26.42 | 222.56 | 268.19 | 167.79 | 229.20 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 36 | 2.35 | 6.58 | 11.34 | 353.56 | 354.10 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 36 | 4.20 | 9.98 | 23.33 | 353.14 | 357.30 |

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
