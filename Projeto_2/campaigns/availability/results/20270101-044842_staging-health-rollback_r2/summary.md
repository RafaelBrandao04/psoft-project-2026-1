# Resumo de Execução — `20270101-044900_staging-health-rollback_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-health-rollback` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T04:49:00Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 5384 | 14.00 | 4.45 | 61.20 | 65.58 | 99.72 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=5384`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 386 | 386 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 316.4 | events.csv |
| TTR | 321.6 | events.csv |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T04:50:10.458Z` | `fault_injected` | update of books-query to a version that cannot reach MongoDB and reports it in its readiness |
| `2027-01-01T04:55:26.877Z` | `fault_detected` | Swarm failed the health check policy and started the rollback |
| `2027-01-01T04:55:32.018Z` | `recovered` | rollback_completed, previous version on every replica |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.wm4l9b14x9dnltzb4yzild87u` | 182 | 4.43 | 9.91 | 23.90 | 335.98 | 340.60 |
| `lms-avail_authnusers.2.w6ei0qjgbddpor3q25brdq4px` | 182 | 4.42 | 9.95 | 17.63 | 341.71 | 343.10 |
| `lms-avail_books-command.1.rem8yqsuew810pbyb9sqk3ato` | 182 | 3.40 | 7.15 | 28.18 | 397.44 | 402.90 |
| `lms-avail_books-command.2.xrw2djuwhz5pkpvy0ulsa0ehd` | 182 | 3.32 | 9.66 | 26.25 | 414.14 | 419.80 |
| `lms-avail_books-query.1.jnz77dnfsa04ihwhvarj2xjvu` | 149 | 6.10 | 33.90 | 100.61 | 249.30 | 272.50 |
| `lms-avail_books-query.1.vkd1xaykpe4qt6dme16r3lrq7` | 182 | 3.25 | 6.96 | 32.17 | 337.53 | 347.80 |
| `lms-avail_books-query.2.iez15razkkrexh9tgwzd09vu6` | 182 | 3.19 | 6.54 | 14.34 | 313.74 | 320.70 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 182 | 4.64 | 11.32 | 14.75 | 90.20 | 101.30 |
| `lms-avail_gateway.2.oix03cjizabtsmznyxu0fnbd8` | 182 | 4.49 | 11.39 | 15.77 | 88.99 | 103.80 |
| `lms-avail_lendings.1.lkipqmiuxnlmfwmpgy5clsfzl` | 182 | 2.10 | 5.18 | 15.90 | 323.65 | 329.30 |
| `lms-avail_lendings.2.qp8wbo25lqk1c3hxwac6f74n1` | 182 | 3.84 | 7.19 | 17.04 | 321.34 | 326.20 |
| `lms-avail_mongo-books.1.e5zai0mzmtg50nr7h3m070rd4` | 182 | 5.83 | 43.48 | 70.73 | 196.46 | 311.70 |
| `lms-avail_postgres-books.1.j94x4k0ybf4qjt9xw42eudab7` | 182 | 2.11 | 7.25 | 9.46 | 167.85 | 174.60 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 182 | 3.08 | 8.24 | 11.18 | 86.89 | 91.98 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 182 | 2.04 | 6.95 | 11.45 | 59.89 | 64.29 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 182 | 1.70 | 7.18 | 10.62 | 51.87 | 60.05 |
| `lms-avail_rabbitmq.1.vrym7r1k8i20h5dlmvcemyw7s` | 182 | 21.73 | 191.07 | 333.35 | 173.42 | 235.80 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 182 | 1.79 | 4.73 | 11.77 | 321.69 | 328.50 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 182 | 2.31 | 5.70 | 24.20 | 326.29 | 331.60 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 182 | 2–2 | 2–2 |
| `lms-avail_books-command` | 182 | 2–2 | 2–2 |
| `lms-avail_books-query` | 182 | 2–2 | 2–2 |
| `lms-avail_gateway` | 182 | 2–2 | 2–2 |
| `lms-avail_lendings` | 182 | 2–2 | 2–2 |
| `lms-avail_mongo-books` | 182 | 1–1 | 1–1 |
| `lms-avail_postgres-books` | 182 | 1–1 | 1–1 |
| `lms-avail_postgres-lendings` | 182 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 182 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 182 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 182 | 1–1 | 1–1 |
| `lms-avail_readers` | 182 | 2–2 | 2–2 |
