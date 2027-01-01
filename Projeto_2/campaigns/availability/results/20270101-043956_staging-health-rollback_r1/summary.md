# Resumo de Execução — `20270101-044012_staging-health-rollback_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-health-rollback` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T04:40:12Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 5389 | 13.99 | 4.82 | 61.55 | 65.29 | 105.63 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=5389`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 386 | 386 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 316.9 | events.csv |
| TTR | 322.1 | events.csv |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T04:41:22.074Z` | `fault_injected` | update of books-query to a version that cannot reach MongoDB and reports it in its readiness |
| `2027-01-01T04:46:38.928Z` | `fault_detected` | Swarm failed the health check policy and started the rollback |
| `2027-01-01T04:46:44.131Z` | `recovered` | rollback_completed, previous version on every replica |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.wm4l9b14x9dnltzb4yzild87u` | 183 | 4.39 | 9.83 | 14.37 | 336.35 | 342.20 |
| `lms-avail_authnusers.2.w6ei0qjgbddpor3q25brdq4px` | 183 | 4.29 | 10.00 | 15.45 | 342.30 | 349.40 |
| `lms-avail_books-command.1.rem8yqsuew810pbyb9sqk3ato` | 183 | 4.09 | 8.93 | 30.06 | 391.71 | 396.40 |
| `lms-avail_books-command.2.xrw2djuwhz5pkpvy0ulsa0ehd` | 183 | 3.73 | 9.25 | 31.11 | 409.57 | 416.40 |
| `lms-avail_books-query.1.o4ltpqmrqeqzp0n3d523zuw8x` | 149 | 6.20 | 48.19 | 104.41 | 247.93 | 260.70 |
| `lms-avail_books-query.1.vkd1xaykpe4qt6dme16r3lrq7` | 183 | 3.78 | 8.74 | 27.05 | 337.48 | 343.70 |
| `lms-avail_books-query.2.iez15razkkrexh9tgwzd09vu6` | 183 | 3.84 | 8.53 | 16.84 | 311.12 | 316.00 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 183 | 4.54 | 11.18 | 14.59 | 88.47 | 102.00 |
| `lms-avail_gateway.2.oix03cjizabtsmznyxu0fnbd8` | 183 | 4.56 | 11.04 | 19.18 | 91.81 | 107.50 |
| `lms-avail_lendings.1.lkipqmiuxnlmfwmpgy5clsfzl` | 183 | 2.08 | 5.09 | 11.06 | 325.18 | 330.60 |
| `lms-avail_lendings.2.qp8wbo25lqk1c3hxwac6f74n1` | 183 | 3.76 | 7.08 | 10.31 | 322.55 | 327.80 |
| `lms-avail_mongo-books.1.e5zai0mzmtg50nr7h3m070rd4` | 183 | 5.08 | 37.05 | 60.25 | 192.66 | 305.40 |
| `lms-avail_postgres-books.1.j94x4k0ybf4qjt9xw42eudab7` | 183 | 2.05 | 7.44 | 10.58 | 169.48 | 175.20 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 183 | 3.10 | 8.06 | 11.90 | 85.35 | 93.53 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 183 | 1.95 | 7.22 | 10.63 | 60.43 | 67.27 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 183 | 1.71 | 7.22 | 9.43 | 52.34 | 58.01 |
| `lms-avail_rabbitmq.1.vrym7r1k8i20h5dlmvcemyw7s` | 183 | 23.78 | 209.92 | 308.90 | 177.40 | 239.90 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 183 | 1.90 | 5.08 | 12.37 | 324.44 | 328.60 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 183 | 1.93 | 5.04 | 8.07 | 329.49 | 335.20 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 183 | 2–2 | 2–2 |
| `lms-avail_books-command` | 183 | 2–2 | 2–2 |
| `lms-avail_books-query` | 183 | 2–2 | 2–2 |
| `lms-avail_gateway` | 183 | 2–2 | 2–2 |
| `lms-avail_lendings` | 183 | 2–2 | 2–2 |
| `lms-avail_mongo-books` | 183 | 1–1 | 1–1 |
| `lms-avail_postgres-books` | 183 | 1–1 | 1–1 |
| `lms-avail_postgres-lendings` | 183 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 183 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 183 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 183 | 1–1 | 1–1 |
| `lms-avail_readers` | 183 | 2–2 | 2–2 |
