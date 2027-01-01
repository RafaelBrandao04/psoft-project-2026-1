# Resumo de Execução — `20270101-045658_staging-undetected-release_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-undetected-release` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T04:56:58Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 7596 | 14.00 | 24.37 | 3007.43 | 3009.92 | 3246.78 | 38.165 | 61.835 | 61.84 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=4697`, `4xx=0`, `5xx=2899`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 61.835 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 543 | 97 | 17.864 | 446 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 33.7 | primeira falha observada |
| TTR | 479.7 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T04:58:07.269Z` | `fault_injected` | update of books-query to a version that cannot reach MongoDB, with the normal readiness |
| `2027-01-01T05:05:02.730Z` | `update_finished` | Swarm: completed |
| `2027-01-01T05:05:22.732Z` | `operator_rollback` | docker service rollback, given by hand |
| `2027-01-01T05:06:06.791Z` | `rollback_finished` | previous version on every replica |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.wm4l9b14x9dnltzb4yzild87u` | 255 | 4.47 | 9.91 | 14.25 | 335.98 | 342.10 |
| `lms-avail_authnusers.2.w6ei0qjgbddpor3q25brdq4px` | 255 | 4.39 | 10.18 | 11.79 | 341.43 | 346.20 |
| `lms-avail_books-command.1.rem8yqsuew810pbyb9sqk3ato` | 255 | 2.92 | 6.81 | 35.06 | 401.37 | 410.20 |
| `lms-avail_books-command.2.xrw2djuwhz5pkpvy0ulsa0ehd` | 255 | 2.94 | 6.89 | 40.69 | 416.02 | 419.30 |
| `lms-avail_books-query.1.i2bab1lqmt08ofjcykwx0c0dl` | 26 | 42.41 | 101.19 | 101.83 | 235.05 | 272.00 |
| `lms-avail_books-query.1.mt91913zqht6isge66t29ge4u` | 157 | 10.32 | 47.67 | 104.16 | 269.38 | 286.30 |
| `lms-avail_books-query.1.vkd1xaykpe4qt6dme16r3lrq7` | 98 | 3.95 | 7.71 | 28.90 | 338.48 | 355.60 |
| `lms-avail_books-query.2.3y0zee0eckwux7abpbqukj942` | 34 | 39.63 | 102.12 | 103.43 | 253.25 | 281.90 |
| `lms-avail_books-query.2.b44a1xozj6y7v75pztggk1mhb` | 217 | 8.27 | 18.95 | 103.22 | 278.76 | 294.60 |
| `lms-avail_books-query.2.iez15razkkrexh9tgwzd09vu6` | 29 | 4.12 | 17.43 | 18.36 | 314.69 | 319.90 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 255 | 4.74 | 11.30 | 21.65 | 92.09 | 104.70 |
| `lms-avail_gateway.2.oix03cjizabtsmznyxu0fnbd8` | 255 | 4.83 | 12.06 | 33.31 | 86.94 | 103.40 |
| `lms-avail_lendings.1.lkipqmiuxnlmfwmpgy5clsfzl` | 255 | 2.27 | 5.67 | 11.51 | 323.69 | 328.30 |
| `lms-avail_lendings.2.qp8wbo25lqk1c3hxwac6f74n1` | 255 | 3.77 | 7.15 | 10.06 | 320.21 | 325.50 |
| `lms-avail_mongo-books.1.e5zai0mzmtg50nr7h3m070rd4` | 255 | 4.28 | 42.79 | 61.36 | 187.96 | 297.20 |
| `lms-avail_postgres-books.1.j94x4k0ybf4qjt9xw42eudab7` | 255 | 2.09 | 7.21 | 9.69 | 167.21 | 172.00 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 255 | 3.33 | 8.99 | 12.71 | 86.99 | 92.99 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 255 | 1.96 | 6.87 | 9.21 | 59.89 | 68.50 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 255 | 1.58 | 6.82 | 9.95 | 51.57 | 60.13 |
| `lms-avail_rabbitmq.1.vrym7r1k8i20h5dlmvcemyw7s` | 255 | 22.03 | 229.73 | 281.36 | 171.80 | 233.90 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 255 | 1.85 | 4.80 | 12.85 | 319.15 | 321.60 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 255 | 1.98 | 4.99 | 23.03 | 324.06 | 329.90 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 255 | 2–2 | 2–2 |
| `lms-avail_books-command` | 255 | 2–2 | 2–2 |
| `lms-avail_books-query` | 255 | 2–3 | 2–2 |
| `lms-avail_gateway` | 255 | 2–2 | 2–2 |
| `lms-avail_lendings` | 255 | 2–2 | 2–2 |
| `lms-avail_mongo-books` | 255 | 1–1 | 1–1 |
| `lms-avail_postgres-books` | 255 | 1–1 | 1–1 |
| `lms-avail_postgres-lendings` | 255 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 255 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 255 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 255 | 1–1 | 1–1 |
| `lms-avail_readers` | 255 | 2–2 | 2–2 |
