# Resumo de Execução — `20270101-020009_staging-lendings-down_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-lendings-down` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T02:00:09Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1880 | 13.49 | 4.08 | 64.92 | 74.51 | 760.17 | 3.511 | 96.489 | 96.49 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1814`, `4xx=0`, `5xx=66`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 96.489 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 140 | 75 | 53.571 | 65 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 0.8 | primeira falha observada |
| TTR | 65.8 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T02:01:20.204Z` | `fault_injected` | all replicas of lms-lendings killed right after accepting an RF3, down for 40 s |
| `2027-01-01T02:01:25.985Z` | `saga_requested` | RF2 accepted without lms-lendings: HTTP 202 |
| `2027-01-01T02:02:00.537Z` | `dependency_returning` | lendings started again (2 replica(s)) |
| `2027-01-01T02:02:29.528Z` | `dependency_back` | lendings healthy |
| `2027-01-01T02:02:29.955Z` | `rf3_finished` | COMPLETED |
| `2027-01-01T02:02:30.319Z` | `rf2_finished` | COMPLETED |
| `2027-01-01T02:02:32.320Z` | `rf3_settled` | COMPLETED after 61.4 s: lending lost, copy LOST, reader blocked |
| `2027-01-01T02:02:34.359Z` | `rf2_settled` | COMPLETED after 55.9 s: CLOSED, account disabled, CLOSED in lms-lendings |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.wm4l9b14x9dnltzb4yzild87u` | 67 | 6.05 | 11.84 | 16.54 | 326.72 | 331.40 |
| `lms-avail_authnusers.2.w6ei0qjgbddpor3q25brdq4px` | 67 | 5.33 | 11.07 | 12.08 | 333.39 | 335.80 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 67 | 2.73 | 5.33 | 25.10 | 407.20 | 408.30 |
| `lms-avail_books-command.2.rv9p9nn2bhw4f69i1bmy46d3m` | 67 | 2.16 | 5.04 | 6.44 | 416.49 | 418.30 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 67 | 2.84 | 5.06 | 25.47 | 308.47 | 313.90 |
| `lms-avail_books-query.2.l293os7fsydttvct2qmcfzy0z` | 67 | 2.62 | 5.35 | 15.42 | 306.09 | 307.00 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 67 | 4.34 | 11.65 | 14.28 | 75.48 | 77.55 |
| `lms-avail_gateway.2.oix03cjizabtsmznyxu0fnbd8` | 67 | 4.78 | 12.51 | 30.21 | 40.87 | 45.75 |
| `lms-avail_lendings.1.2bdxt1d7xbx8u2x3kii07j2zq` | 16 | 7.52 | 14.15 | 16.14 | 328.37 | 333.80 |
| `lms-avail_lendings.1.lkipqmiuxnlmfwmpgy5clsfzl` | 31 | 39.39 | 101.81 | 102.11 | 261.65 | 306.50 |
| `lms-avail_lendings.2.io8kftf93inzqs69whvprfatd` | 16 | 6.02 | 11.21 | 11.65 | 329.74 | 331.60 |
| `lms-avail_lendings.2.qp8wbo25lqk1c3hxwac6f74n1` | 31 | 44.91 | 100.83 | 102.07 | 270.10 | 316.50 |
| `lms-avail_mongo-books.1.rodauz0hblua42g75pu10vbfh` | 67 | 5.41 | 43.89 | 48.23 | 107.49 | 220.40 |
| `lms-avail_postgres-books.1.pbbogragzilpzbt5k4uyzyjqh` | 67 | 2.00 | 7.02 | 7.29 | 68.21 | 72.64 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 67 | 3.12 | 10.48 | 21.73 | 58.00 | 71.83 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 67 | 2.60 | 8.63 | 18.99 | 59.90 | 64.23 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 67 | 1.70 | 6.58 | 7.16 | 60.21 | 68.45 |
| `lms-avail_rabbitmq.1.vrym7r1k8i20h5dlmvcemyw7s` | 67 | 19.18 | 173.42 | 272.69 | 169.00 | 232.10 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 67 | 2.52 | 5.62 | 25.80 | 359.99 | 364.60 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 67 | 2.27 | 6.01 | 7.71 | 366.94 | 372.60 |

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
