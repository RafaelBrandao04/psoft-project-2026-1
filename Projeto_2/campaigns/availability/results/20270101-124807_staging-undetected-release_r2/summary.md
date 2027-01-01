# Resumo de Execução — `20270101-124825_staging-undetected-release_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-undetected-release` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T12:48:25Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 7652 | 14.00 | 25.69 | 3007.96 | 3011.41 | 3774.79 | 38.382 | 61.618 | 61.62 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=4715`, `4xx=0`, `5xx=2937`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 61.618 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 547 | 96 | 17.550 | 451 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 31.9 | primeira falha observada |
| TTR | 482.9 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T12:49:35.062Z` | `fault_injected` | update of books-query to a version that cannot reach MongoDB, with the normal readiness |
| `2027-01-01T12:56:29.951Z` | `update_finished` | Swarm: completed |
| `2027-01-01T12:56:49.952Z` | `operator_rollback` | docker service rollback, given by hand |
| `2027-01-01T12:57:38.724Z` | `rollback_finished` | previous version on every replica |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.wm4l9b14x9dnltzb4yzild87u` | 256 | 4.45 | 10.56 | 20.60 | 335.74 | 341.30 |
| `lms-avail_authnusers.2.w6ei0qjgbddpor3q25brdq4px` | 256 | 4.72 | 10.03 | 72.31 | 341.02 | 351.80 |
| `lms-avail_books-command.1.rem8yqsuew810pbyb9sqk3ato` | 256 | 2.80 | 7.07 | 16.23 | 405.64 | 411.40 |
| `lms-avail_books-command.2.xrw2djuwhz5pkpvy0ulsa0ehd` | 256 | 2.54 | 6.25 | 12.79 | 415.78 | 425.40 |
| `lms-avail_books-query.1.cp2020yyrik4bag1ivp5tvrpe` | 157 | 10.48 | 37.71 | 104.85 | 286.68 | 300.30 |
| `lms-avail_books-query.1.i2bab1lqmt08ofjcykwx0c0dl` | 98 | 5.84 | 12.12 | 34.97 | 294.20 | 302.70 |
| `lms-avail_books-query.1.v97gud63reatz499xei13e02j` | 26 | 38.42 | 101.97 | 103.93 | 255.02 | 288.10 |
| `lms-avail_books-query.2.3y0zee0eckwux7abpbqukj942` | 29 | 4.26 | 8.44 | 12.29 | 295.31 | 300.00 |
| `lms-avail_books-query.2.lt12vxnt53td2rxc0n0b38n69` | 36 | 37.91 | 101.24 | 104.25 | 267.97 | 296.20 |
| `lms-avail_books-query.2.o5xh07l43bpveem6vmek14r9a` | 217 | 8.64 | 18.36 | 102.54 | 276.10 | 287.40 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 256 | 4.82 | 11.70 | 15.72 | 92.63 | 106.10 |
| `lms-avail_gateway.2.oix03cjizabtsmznyxu0fnbd8` | 256 | 4.96 | 11.29 | 44.82 | 85.53 | 100.90 |
| `lms-avail_lendings.1.lkipqmiuxnlmfwmpgy5clsfzl` | 256 | 3.06 | 6.88 | 39.81 | 324.19 | 330.40 |
| `lms-avail_lendings.2.qp8wbo25lqk1c3hxwac6f74n1` | 256 | 3.70 | 7.20 | 47.01 | 318.59 | 323.40 |
| `lms-avail_mongo-books.1.e5zai0mzmtg50nr7h3m070rd4` | 256 | 4.29 | 38.73 | 57.26 | 199.17 | 319.40 |
| `lms-avail_postgres-books.1.j94x4k0ybf4qjt9xw42eudab7` | 256 | 2.13 | 7.65 | 15.73 | 162.74 | 171.40 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 256 | 3.67 | 9.76 | 23.24 | 88.20 | 94.35 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 256 | 1.96 | 7.13 | 9.24 | 59.92 | 68.61 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 256 | 1.57 | 6.78 | 10.76 | 51.14 | 57.41 |
| `lms-avail_rabbitmq.1.vrym7r1k8i20h5dlmvcemyw7s` | 256 | 22.86 | 231.62 | 351.93 | 172.28 | 236.70 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 256 | 2.22 | 5.21 | 29.88 | 318.07 | 330.80 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 256 | 2.02 | 5.09 | 19.49 | 321.31 | 328.50 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 256 | 2–2 | 2–2 |
| `lms-avail_books-command` | 256 | 2–2 | 2–2 |
| `lms-avail_books-query` | 256 | 2–3 | 2–2 |
| `lms-avail_gateway` | 256 | 2–2 | 2–2 |
| `lms-avail_lendings` | 256 | 2–2 | 2–2 |
| `lms-avail_mongo-books` | 256 | 1–1 | 1–1 |
| `lms-avail_postgres-books` | 256 | 1–1 | 1–1 |
| `lms-avail_postgres-lendings` | 256 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 256 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 256 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 256 | 1–1 | 1–1 |
| `lms-avail_readers` | 256 | 2–2 | 2–2 |
