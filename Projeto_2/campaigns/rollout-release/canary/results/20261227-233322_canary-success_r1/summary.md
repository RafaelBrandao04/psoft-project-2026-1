# Resumo de Execução — `20261227-233323_canary-success_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `canary-success` (rep. `1`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-27T23:33:23Z` |
| Commit / Branch | `3dd2b435fb20` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 3577 | 9.99 | 16.83 | 110.88 | 317.58 | 1458.99 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=3577`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 359 | 359 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-27T23:34:00.971Z` | `canary_started` | 2.0.2-3dd2b43 on green, live 2.0.2-d9afa3b |
| `2026-12-27T23:35:34.927Z` | `candidate_ready` | 2 replicas per role UP in Traefik |
| `2026-12-27T23:35:37.659Z` | `step_10` | 10 % of the requests on green |
| `2026-12-27T23:36:32.695Z` | `step_25` | 25 % of the requests on green |
| `2026-12-27T23:37:19.679Z` | `step_50` | 50 % of the requests on green |
| `2026-12-27T23:38:02.170Z` | `step_100` | 100 % of the requests on green |
| `2026-12-27T23:38:55.765Z` | `promoted` | 2.0.2-3dd2b43 live on green; 2.0.2-d9afa3b scaled to 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6` | 143 | 4.28 | 7.96 | 22.61 | 23.88 | 25.97 |
| `lmscanary_authnusers.1.8kez5hmnsklgv1trx63qwcqij` | 144 | 6.35 | 28.95 | 77.31 | 373.27 | 380.00 |
| `lmscanary_books-command-blue.1.b7sc27s1c6dfxu8ftnkur2c4w` | 130 | 9.42 | 30.40 | 52.67 | 375.03 | 383.50 |
| `lmscanary_books-command-blue.2.odd2q4kt943wdwnya0a5qhms7` | 130 | 8.75 | 27.90 | 45.44 | 385.44 | 391.50 |
| `lmscanary_books-command-green.1.xxwt5p7vibwp8pp7uigam9yi7` | 128 | 46.96 | 326.58 | 389.63 | 337.82 | 371.60 |
| `lmscanary_books-command-green.2.4f7td7lw4v3ehp4495wv7bfbu` | 128 | 45.41 | 319.27 | 357.48 | 349.87 | 384.10 |
| `lmscanary_books-query-blue.1.ynvs8rmfy5x35q3ebqotk31vg` | 130 | 11.82 | 42.81 | 129.55 | 299.79 | 307.20 |
| `lmscanary_books-query-blue.2.0ffgrh98sj56cnu4bman7zmqn` | 130 | 12.27 | 43.75 | 135.43 | 300.13 | 303.50 |
| `lmscanary_books-query-green.1.qbvyqq400e20z43qzzlsjy0wm` | 128 | 37.92 | 289.83 | 384.45 | 262.77 | 287.50 |
| `lmscanary_books-query-green.2.2r5yofjwuywqdtd6qpzbpr7wv` | 128 | 42.00 | 325.06 | 452.27 | 274.39 | 300.30 |
| `lmscanary_mongo.1.xif8m097ap4omh4b02a5ww8hb` | 144 | 24.00 | 115.70 | 145.37 | 116.82 | 218.20 |
| `lmscanary_postgres.1.wjy010hcx3z9ykg6jzx6500wh` | 144 | 4.59 | 22.82 | 29.79 | 128.89 | 144.60 |
| `lmscanary_rabbitmq.1.jcjsw31m6yy7kdgy7gj4apt55` | 144 | 45.92 | 247.27 | 364.76 | 152.80 | 207.60 |
| `lmscanary_traefik.1.rl81alk1vzuaf5jfskkoi8leb` | 144 | 8.78 | 31.71 | 42.86 | 39.21 | 57.36 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 144 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 144 | 0–2 | 0–2 |
| `lmscanary_books-command-green` | 144 | 0–2 | 0–2 |
| `lmscanary_books-query-blue` | 144 | 0–2 | 0–2 |
| `lmscanary_books-query-green` | 144 | 0–2 | 0–2 |
| `lmscanary_mongo` | 144 | 1–1 | 1–1 |
| `lmscanary_postgres` | 144 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 144 | 1–1 | 1–1 |
| `lmscanary_traefik` | 144 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 357 | 356 | 99.72 | 26.93 | 69.16 |
