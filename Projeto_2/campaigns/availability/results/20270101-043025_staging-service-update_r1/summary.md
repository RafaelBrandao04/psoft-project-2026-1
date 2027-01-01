# Resumo de Execução — `20270101-043041_staging-service-update_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-service-update` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T04:30:41Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 6704 | 13.99 | 5.92 | 61.76 | 67.68 | 445.33 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=6704`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 479 | 479 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T04:31:50.863Z` | `update_started` | rolling update of books-command and books-query to ghcr.io/rafaelbrandao04/lms-books@sha256:6acd9767ae884c97cb238dee412b16c15905b40376fce0e62cb44a08e2db3489 |
| `2027-01-01T04:38:46.722Z` | `update_finished` | books-command: completed, books-query: completed |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.wm4l9b14x9dnltzb4yzild87u` | 227 | 4.55 | 10.65 | 21.34 | 336.97 | 341.30 |
| `lms-avail_authnusers.2.w6ei0qjgbddpor3q25brdq4px` | 227 | 4.43 | 10.25 | 14.60 | 342.11 | 346.40 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 101 | 1.88 | 5.13 | 7.98 | 415.87 | 420.30 |
| `lms-avail_books-command.1.rem8yqsuew810pbyb9sqk3ato` | 142 | 13.54 | 97.74 | 102.97 | 361.45 | 385.80 |
| `lms-avail_books-command.2.rv9p9nn2bhw4f69i1bmy46d3m` | 32 | 1.83 | 5.38 | 6.18 | 417.71 | 419.80 |
| `lms-avail_books-command.2.xrw2djuwhz5pkpvy0ulsa0ehd` | 211 | 10.87 | 96.96 | 101.75 | 387.39 | 409.10 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 28 | 3.35 | 6.58 | 35.11 | 281.42 | 294.40 |
| `lms-avail_books-query.1.vkd1xaykpe4qt6dme16r3lrq7` | 211 | 10.70 | 22.42 | 101.87 | 321.59 | 354.70 |
| `lms-avail_books-query.2.iez15razkkrexh9tgwzd09vu6` | 144 | 12.35 | 37.07 | 103.70 | 293.06 | 307.80 |
| `lms-avail_books-query.2.l293os7fsydttvct2qmcfzy0z` | 94 | 2.25 | 5.21 | 6.77 | 280.03 | 291.00 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 227 | 4.98 | 12.26 | 20.42 | 87.23 | 103.80 |
| `lms-avail_gateway.2.oix03cjizabtsmznyxu0fnbd8` | 227 | 4.80 | 11.14 | 36.45 | 95.38 | 112.00 |
| `lms-avail_lendings.1.lkipqmiuxnlmfwmpgy5clsfzl` | 227 | 4.03 | 10.58 | 86.17 | 326.97 | 334.40 |
| `lms-avail_lendings.2.qp8wbo25lqk1c3hxwac6f74n1` | 227 | 3.65 | 7.25 | 20.53 | 324.18 | 337.10 |
| `lms-avail_mongo-books.1.e5zai0mzmtg50nr7h3m070rd4` | 227 | 5.36 | 42.10 | 66.74 | 200.74 | 316.70 |
| `lms-avail_postgres-books.1.j94x4k0ybf4qjt9xw42eudab7` | 227 | 2.40 | 7.34 | 17.46 | 171.07 | 188.20 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 227 | 2.97 | 8.14 | 13.08 | 81.91 | 88.05 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 227 | 2.02 | 7.02 | 10.33 | 60.45 | 68.17 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 227 | 1.71 | 7.29 | 10.18 | 52.36 | 62.22 |
| `lms-avail_rabbitmq.1.vrym7r1k8i20h5dlmvcemyw7s` | 227 | 24.18 | 239.65 | 319.97 | 185.24 | 260.30 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 227 | 2.14 | 5.32 | 15.51 | 327.17 | 341.30 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 227 | 2.33 | 5.51 | 22.50 | 333.00 | 346.60 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 227 | 2–2 | 2–2 |
| `lms-avail_books-command` | 227 | 2–3 | 2–2 |
| `lms-avail_books-query` | 227 | 2–3 | 2–2 |
| `lms-avail_gateway` | 227 | 2–2 | 2–2 |
| `lms-avail_lendings` | 227 | 2–2 | 2–2 |
| `lms-avail_mongo-books` | 227 | 1–1 | 1–1 |
| `lms-avail_postgres-books` | 227 | 1–1 | 1–1 |
| `lms-avail_postgres-lendings` | 227 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 227 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 227 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 227 | 1–1 | 1–1 |
| `lms-avail_readers` | 227 | 2–2 | 2–2 |
