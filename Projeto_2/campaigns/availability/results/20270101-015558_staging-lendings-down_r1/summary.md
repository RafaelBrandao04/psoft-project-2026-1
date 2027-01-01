# Resumo de Execução — `20270101-015614_staging-lendings-down_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-lendings-down` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T01:56:14Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1906 | 13.51 | 4.14 | 66.42 | 77.01 | 792.92 | 3.463 | 96.537 | 96.54 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1840`, `4xx=0`, `5xx=66`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 96.537 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 142 | 77 | 54.225 | 65 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 0.5 | primeira falha observada |
| TTR | 65.5 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T01:57:27.533Z` | `fault_injected` | all replicas of lms-lendings killed right after accepting an RF3, down for 40 s |
| `2027-01-01T01:57:33.542Z` | `saga_requested` | RF2 accepted without lms-lendings: HTTP 202 |
| `2027-01-01T01:58:07.534Z` | `dependency_returning` | lendings started again (2 replica(s)) |
| `2027-01-01T01:58:36.518Z` | `dependency_back` | lendings healthy |
| `2027-01-01T01:58:36.879Z` | `rf3_finished` | COMPLETED |
| `2027-01-01T01:58:37.271Z` | `rf2_finished` | COMPLETED |
| `2027-01-01T01:58:39.337Z` | `rf3_settled` | COMPLETED after 0.1 s: lending lost, copy LOST, reader blocked |
| `2027-01-01T01:58:41.341Z` | `rf2_settled` | COMPLETED after 55.4 s: CLOSED, account disabled, CLOSED in lms-lendings |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.wm4l9b14x9dnltzb4yzild87u` | 67 | 6.84 | 13.88 | 21.40 | 318.36 | 327.50 |
| `lms-avail_authnusers.2.w6ei0qjgbddpor3q25brdq4px` | 67 | 7.00 | 14.52 | 37.76 | 323.58 | 329.70 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 67 | 2.41 | 5.99 | 21.46 | 406.39 | 408.10 |
| `lms-avail_books-command.2.rv9p9nn2bhw4f69i1bmy46d3m` | 67 | 2.91 | 5.89 | 21.10 | 415.23 | 419.90 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 67 | 2.11 | 5.26 | 5.78 | 307.95 | 312.70 |
| `lms-avail_books-query.2.l293os7fsydttvct2qmcfzy0z` | 67 | 2.88 | 7.02 | 16.49 | 305.56 | 306.70 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 67 | 4.88 | 10.89 | 12.49 | 76.02 | 89.47 |
| `lms-avail_gateway.2.oix03cjizabtsmznyxu0fnbd8` | 67 | 4.48 | 11.02 | 12.42 | 40.44 | 52.99 |
| `lms-avail_lendings.1.2bdxt1d7xbx8u2x3kii07j2zq` | 31 | 42.13 | 103.34 | 104.59 | 272.87 | 318.20 |
| `lms-avail_lendings.1.zvpkhwf9hcmbjeiwbji6synq6` | 17 | 1.89 | 4.66 | 5.16 | 369.70 | 373.40 |
| `lms-avail_lendings.2.io8kftf93inzqs69whvprfatd` | 31 | 37.88 | 101.25 | 102.65 | 277.54 | 317.40 |
| `lms-avail_lendings.2.zb377qrttq9n0894wioa6ac8f` | 17 | 3.91 | 7.23 | 7.65 | 348.22 | 348.90 |
| `lms-avail_mongo-books.1.rodauz0hblua42g75pu10vbfh` | 67 | 6.33 | 46.59 | 59.14 | 106.53 | 217.40 |
| `lms-avail_postgres-books.1.pbbogragzilpzbt5k4uyzyjqh` | 67 | 2.21 | 6.93 | 13.61 | 67.95 | 74.89 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 67 | 2.85 | 11.01 | 14.99 | 58.75 | 73.24 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 67 | 2.42 | 6.80 | 21.43 | 61.07 | 63.84 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 67 | 1.87 | 7.24 | 13.11 | 60.06 | 65.22 |
| `lms-avail_rabbitmq.1.vrym7r1k8i20h5dlmvcemyw7s` | 67 | 20.33 | 113.22 | 277.78 | 166.56 | 227.40 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 67 | 3.04 | 7.71 | 35.71 | 357.60 | 361.70 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 67 | 3.99 | 10.51 | 58.00 | 363.72 | 378.40 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 67 | 2–2 | 2–2 |
| `lms-avail_books-command` | 67 | 2–2 | 2–2 |
| `lms-avail_books-query` | 67 | 2–2 | 2–2 |
| `lms-avail_gateway` | 67 | 2–2 | 2–2 |
| `lms-avail_lendings` | 67 | 0–2 | 0–2 |
| `lms-avail_mongo-books` | 67 | 1–1 | 1–1 |
| `lms-avail_postgres-books` | 67 | 1–1 | 1–1 |
| `lms-avail_postgres-lendings` | 67 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 67 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 67 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 67 | 1–1 | 1–1 |
| `lms-avail_readers` | 67 | 2–2 | 2–2 |
