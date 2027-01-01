# Resumo de Execução — `20270101-152641_canary-success_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `canary-success` (rep. `3`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T15:26:41Z` |
| Commit / Branch | `f76d771f2ca6` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2453 | 9.99 | 7.30 | 20.53 | 37.36 | 166.77 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=2453`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 246 | 246 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T15:27:14.485Z` | `canary_started` | 2.0.2-2976eaf on green, live 2.0.2-fe3eee9 |
| `2027-01-01T15:27:44.433Z` | `candidate_ready` | 2 replicas per role UP in Traefik |
| `2027-01-01T15:27:47.413Z` | `step_10` | 10 % of the requests on green |
| `2027-01-01T15:28:23.795Z` | `step_25` | 25 % of the requests on green |
| `2027-01-01T15:28:59.858Z` | `step_50` | 50 % of the requests on green |
| `2027-01-01T15:29:33.206Z` | `step_100` | 100 % of the requests on green |
| `2027-01-01T15:30:19.006Z` | `promoted` | 2.0.2-2976eaf live on green; 2.0.2-fe3eee9 scaled to 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6` | 117 | 2.22 | 3.30 | 4.54 | 21.81 | 24.12 |
| `lmscanary_authnusers.1.8wox3v9mf2mrwul79roh0hdjn` | 118 | 2.53 | 11.94 | 27.92 | 341.68 | 347.60 |
| `lmscanary_books-command-blue.1.l2by1ne640ng261dib37v69xg` | 103 | 2.78 | 8.35 | 13.16 | 405.26 | 414.30 |
| `lmscanary_books-command-blue.2.yiydu7r7t2oof4xd4nq254rmc` | 103 | 2.72 | 8.44 | 15.34 | 396.68 | 403.30 |
| `lmscanary_books-command-green.1.o2bw0t436k0ksrwz72iwroirq` | 103 | 34.23 | 292.98 | 346.08 | 364.38 | 388.90 |
| `lmscanary_books-command-green.2.9274ct5msomeh3dil9458yf8n` | 103 | 31.21 | 283.56 | 350.26 | 365.85 | 394.90 |
| `lmscanary_books-query-blue.1.il5hw9gyhvgpyaer7n0im0ynw` | 103 | 3.66 | 11.24 | 28.75 | 312.72 | 316.70 |
| `lmscanary_books-query-blue.2.5xaqd7zwxu6n4nofajd1qwqjz` | 103 | 4.49 | 12.16 | 56.48 | 309.67 | 318.30 |
| `lmscanary_books-query-green.1.ufit8mz6yuo5b2pwkrlbi2yj2` | 103 | 31.17 | 312.50 | 377.97 | 286.28 | 307.70 |
| `lmscanary_books-query-green.2.j4wjfgjc4jvoppdcwx45xj02n` | 103 | 29.95 | 259.37 | 392.98 | 279.49 | 299.40 |
| `lmscanary_mongo.1.r6tyc837z7unyhe18n23hn4xc` | 118 | 11.96 | 53.83 | 86.48 | 87.16 | 198.70 |
| `lmscanary_postgres.1.439mkjy7xd9wntcldg10gthd9` | 118 | 2.52 | 9.09 | 11.50 | 125.85 | 143.00 |
| `lmscanary_rabbitmq.1.kw4cpu397ddbhwb60y2m7q641` | 118 | 26.64 | 252.86 | 305.61 | 146.71 | 209.50 |
| `lmscanary_traefik.1.387wu5kfn4og3983fj28rcbn9` | 118 | 4.49 | 11.65 | 44.37 | 32.55 | 40.06 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 118 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 118 | 0–2 | 0–2 |
| `lmscanary_books-command-green` | 118 | 0–2 | 0–2 |
| `lmscanary_books-query-blue` | 118 | 0–2 | 0–2 |
| `lmscanary_books-query-green` | 118 | 0–2 | 0–2 |
| `lmscanary_mongo` | 118 | 1–1 | 1–1 |
| `lmscanary_postgres` | 118 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 118 | 1–1 | 1–1 |
| `lmscanary_traefik` | 118 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 246 | 246 | 100.00 | 11.39 | 26.01 |
