# Resumo de Execução — `20270101-154257_beta-success_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `beta-success` (rep. `3`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T15:42:57Z` |
| Commit / Branch | `f76d771f2ca6` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2767 | 9.32 | 6.66 | 9.31 | 11.93 | 199.12 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1722`, `4xx=1045`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 257 | 257 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T15:43:32.360Z` | `stage_set` | OFF v10: start of the progression |
| `2027-01-01T15:43:36.423Z` | `stage_applied` | OFF v10 on 2 query replicas in 3753 ms |
| `2027-01-01T15:43:39.167Z` | `audience_checked` | OFF: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T15:43:39.615Z` | `stage_set` | INTERNAL v11: progression OFF -> INTERNAL (criteria.env) |
| `2027-01-01T15:43:41.841Z` | `stage_applied` | INTERNAL v11 on 2 query replicas in 1940 ms |
| `2027-01-01T15:43:44.494Z` | `audience_checked` | INTERNAL: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T15:43:46.642Z` | `observation_started` | INTERNAL: 60 s |
| `2027-01-01T15:44:49.378Z` | `criteria_met` | INTERNAL: 123 requests and 36 answers (0.78 useful) of the internal cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2027-01-01T15:44:49.772Z` | `stage_set` | BETA v12: progression INTERNAL -> BETA (criteria.env) |
| `2027-01-01T15:44:51.874Z` | `stage_applied` | BETA v12 on 2 query replicas in 1778 ms |
| `2027-01-01T15:44:54.643Z` | `audience_checked` | BETA: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T15:44:56.561Z` | `observation_started` | BETA: 90 s |
| `2027-01-01T15:46:29.466Z` | `criteria_met` | BETA: 277 requests and 82 answers (0.80 useful) of the beta cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2027-01-01T15:46:29.846Z` | `stage_set` | GENERAL v13: progression BETA -> GENERAL (criteria.env) |
| `2027-01-01T15:46:33.744Z` | `stage_applied` | GENERAL v13 on 2 query replicas in 3590 ms |
| `2027-01-01T15:46:36.570Z` | `audience_checked` | GENERAL: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T15:46:38.605Z` | `observation_started` | GENERAL: 45 s |
| `2027-01-01T15:47:26.088Z` | `criteria_met` | GENERAL: 141 requests and 43 answers (0.84 useful) of the public cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2027-01-01T15:47:26.174Z` | `released` | GENERAL: every user sees related-books |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6-beta` | 144 | 1.65 | 2.60 | 3.93 | 22.37 | 25.50 |
| `lmscanary_authnusers.1.8wox3v9mf2mrwul79roh0hdjn` | 145 | 2.57 | 10.52 | 40.41 | 360.49 | 365.80 |
| `lmscanary_books-command-green.1.o2bw0t436k0ksrwz72iwroirq` | 145 | 2.67 | 6.46 | 31.68 | 409.77 | 416.00 |
| `lmscanary_books-command-green.2.9274ct5msomeh3dil9458yf8n` | 145 | 2.51 | 5.99 | 18.32 | 410.78 | 416.60 |
| `lmscanary_books-query-green.1.ufit8mz6yuo5b2pwkrlbi2yj2` | 145 | 3.74 | 9.45 | 41.40 | 318.90 | 324.20 |
| `lmscanary_books-query-green.2.j4wjfgjc4jvoppdcwx45xj02n` | 145 | 3.75 | 8.31 | 65.12 | 313.13 | 319.50 |
| `lmscanary_mongo.1.r6tyc837z7unyhe18n23hn4xc` | 145 | 9.52 | 45.72 | 56.75 | 87.87 | 196.10 |
| `lmscanary_postgres.1.439mkjy7xd9wntcldg10gthd9` | 145 | 1.73 | 6.57 | 7.60 | 102.27 | 109.90 |
| `lmscanary_rabbitmq.1.kw4cpu397ddbhwb60y2m7q641` | 145 | 28.56 | 252.89 | 321.38 | 146.39 | 206.40 |
| `lmscanary_traefik.1.387wu5kfn4og3983fj28rcbn9` | 145 | 2.99 | 8.58 | 12.06 | 37.03 | 48.02 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 145 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 145 | 0–0 | 0–0 |
| `lmscanary_books-command-green` | 145 | 2–2 | 2–2 |
| `lmscanary_books-query-blue` | 145 | 0–0 | 0–0 |
| `lmscanary_books-query-green` | 145 | 2–2 | 2–2 |
| `lmscanary_mongo` | 145 | 1–1 | 1–1 |
| `lmscanary_postgres` | 145 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 145 | 1–1 | 1–1 |
| `lmscanary_traefik` | 145 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 298 | 298 | 100.00 | 11.72 | 26.11 |
