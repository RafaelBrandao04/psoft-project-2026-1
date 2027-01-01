# Resumo de Execução — `20270101-125904_staging-service-update_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-service-update` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T12:59:04Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 6774 | 13.99 | 6.03 | 61.32 | 67.11 | 589.99 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=6774`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 485 | 485 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T13:00:13.997Z` | `update_started` | rolling update of books-command and books-query to ghcr.io/rafaelbrandao04/lms-books@sha256:6acd9767ae884c97cb238dee412b16c15905b40376fce0e62cb44a08e2db3489 |
| `2027-01-01T13:07:14.971Z` | `update_finished` | books-command: completed, books-query: completed |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.wm4l9b14x9dnltzb4yzild87u` | 229 | 4.28 | 10.13 | 21.04 | 320.66 | 333.50 |
| `lms-avail_authnusers.2.w6ei0qjgbddpor3q25brdq4px` | 229 | 4.61 | 10.18 | 47.68 | 326.94 | 340.20 |
| `lms-avail_books-command.1.rem8yqsuew810pbyb9sqk3ato` | 102 | 2.37 | 5.83 | 18.55 | 406.10 | 410.70 |
| `lms-avail_books-command.1.y0aklpxlf88lcarceuhhqk23v` | 143 | 13.26 | 97.61 | 102.21 | 358.31 | 386.20 |
| `lms-avail_books-command.2.jzx95ww7hlp2otf81vo8s2be3` | 214 | 11.45 | 97.71 | 103.34 | 401.00 | 429.10 |
| `lms-avail_books-command.2.xrw2djuwhz5pkpvy0ulsa0ehd` | 33 | 2.46 | 6.32 | 6.90 | 411.97 | 414.40 |
| `lms-avail_books-query.1.grj2ihkilti05sy0sx49h4f8g` | 148 | 12.08 | 82.20 | 103.30 | 303.03 | 320.90 |
| `lms-avail_books-query.1.v97gud63reatz499xei13e02j` | 92 | 6.37 | 12.21 | 28.74 | 300.05 | 307.50 |
| `lms-avail_books-query.2.jueq3gb3ofttmizgnzclea0am` | 214 | 10.48 | 41.05 | 100.00 | 283.57 | 316.50 |
| `lms-avail_books-query.2.lt12vxnt53td2rxc0n0b38n69` | 26 | 5.21 | 8.96 | 10.37 | 301.48 | 303.10 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 229 | 5.09 | 12.51 | 36.03 | 86.16 | 98.57 |
| `lms-avail_gateway.2.oix03cjizabtsmznyxu0fnbd8` | 229 | 4.69 | 11.73 | 20.37 | 80.81 | 93.96 |
| `lms-avail_lendings.1.lkipqmiuxnlmfwmpgy5clsfzl` | 229 | 4.11 | 7.75 | 11.56 | 313.62 | 322.30 |
| `lms-avail_lendings.2.qp8wbo25lqk1c3hxwac6f74n1` | 229 | 2.42 | 5.39 | 9.58 | 305.08 | 316.70 |
| `lms-avail_mongo-books.1.e5zai0mzmtg50nr7h3m070rd4` | 229 | 5.46 | 45.03 | 66.21 | 216.98 | 338.70 |
| `lms-avail_postgres-books.1.j94x4k0ybf4qjt9xw42eudab7` | 229 | 2.21 | 7.38 | 10.28 | 166.82 | 183.10 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 229 | 3.45 | 8.81 | 10.44 | 89.40 | 96.98 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 229 | 2.03 | 7.22 | 9.86 | 59.86 | 67.71 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 229 | 1.71 | 7.22 | 11.27 | 51.09 | 57.04 |
| `lms-avail_rabbitmq.1.vrym7r1k8i20h5dlmvcemyw7s` | 229 | 23.91 | 206.78 | 290.93 | 157.34 | 224.30 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 229 | 1.90 | 5.04 | 14.03 | 309.68 | 317.90 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 229 | 1.99 | 4.98 | 12.68 | 305.46 | 317.40 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 229 | 2–2 | 2–2 |
| `lms-avail_books-command` | 229 | 2–3 | 2–2 |
| `lms-avail_books-query` | 229 | 2–3 | 2–2 |
| `lms-avail_gateway` | 229 | 2–2 | 2–2 |
| `lms-avail_lendings` | 229 | 2–2 | 2–2 |
| `lms-avail_mongo-books` | 229 | 1–1 | 1–1 |
| `lms-avail_postgres-books` | 229 | 1–1 | 1–1 |
| `lms-avail_postgres-lendings` | 229 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 229 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 229 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 229 | 1–1 | 1–1 |
| `lms-avail_readers` | 229 | 2–2 | 2–2 |
