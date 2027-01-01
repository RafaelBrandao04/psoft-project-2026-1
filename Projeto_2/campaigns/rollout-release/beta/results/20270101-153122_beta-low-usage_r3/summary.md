# Resumo de Execução — `20270101-153207_beta-low-usage_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `beta-low-usage` (rep. `3`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T15:32:07Z` |
| Commit / Branch | `f76d771f2ca6` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1366 | 5.61 | 6.37 | 11.03 | 15.36 | 26.21 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=543`, `4xx=823`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 203 | 203 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T15:32:42.691Z` | `stage_set` | OFF v1: start of the progression |
| `2027-01-01T15:32:46.676Z` | `stage_applied` | OFF v1 on 2 query replicas in 3679 ms |
| `2027-01-01T15:32:49.313Z` | `audience_checked` | OFF: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T15:32:49.838Z` | `stage_set` | INTERNAL v2: progression OFF -> INTERNAL (criteria.env) |
| `2027-01-01T15:32:53.863Z` | `stage_applied` | INTERNAL v2 on 2 query replicas in 3832 ms |
| `2027-01-01T15:32:56.589Z` | `audience_checked` | INTERNAL: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T15:32:58.632Z` | `observation_started` | INTERNAL: 60 s |
| `2027-01-01T15:34:01.243Z` | `criteria_met` | INTERNAL: 124 requests and 36 answers (0.78 useful) of the internal cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2027-01-01T15:34:01.645Z` | `stage_set` | BETA v3: progression INTERNAL -> BETA (criteria.env) |
| `2027-01-01T15:34:05.720Z` | `stage_applied` | BETA v3 on 2 query replicas in 3779 ms |
| `2027-01-01T15:34:08.532Z` | `audience_checked` | BETA: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T15:34:10.482Z` | `observation_started` | BETA: 90 s |
| `2027-01-01T15:35:43.034Z` | `held` | BETA kept: 10 requests of the beta cohort < 40;3 feedback answers of the beta cohort < 8;useful ratio 0.33 < 0.6 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6-beta` | 118 | 1.35 | 2.08 | 2.38 | 19.99 | 22.09 |
| `lmscanary_authnusers.1.8wox3v9mf2mrwul79roh0hdjn` | 119 | 2.61 | 8.19 | 44.61 | 351.30 | 357.80 |
| `lmscanary_books-command-green.1.o2bw0t436k0ksrwz72iwroirq` | 119 | 1.99 | 6.21 | 13.65 | 394.97 | 398.30 |
| `lmscanary_books-command-green.2.9274ct5msomeh3dil9458yf8n` | 119 | 1.97 | 5.77 | 9.77 | 397.31 | 404.20 |
| `lmscanary_books-query-green.1.ufit8mz6yuo5b2pwkrlbi2yj2` | 119 | 3.08 | 8.62 | 15.40 | 311.39 | 314.60 |
| `lmscanary_books-query-green.2.j4wjfgjc4jvoppdcwx45xj02n` | 119 | 3.28 | 9.68 | 15.18 | 304.34 | 306.90 |
| `lmscanary_mongo.1.r6tyc837z7unyhe18n23hn4xc` | 119 | 9.46 | 44.74 | 47.73 | 88.12 | 199.10 |
| `lmscanary_postgres.1.439mkjy7xd9wntcldg10gthd9` | 119 | 1.65 | 6.52 | 7.07 | 102.16 | 106.70 |
| `lmscanary_rabbitmq.1.kw4cpu397ddbhwb60y2m7q641` | 119 | 28.11 | 250.15 | 273.45 | 146.69 | 208.40 |
| `lmscanary_traefik.1.387wu5kfn4og3983fj28rcbn9` | 119 | 2.73 | 8.83 | 11.01 | 35.26 | 47.72 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 119 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 119 | 0–0 | 0–0 |
| `lmscanary_books-command-green` | 119 | 2–2 | 2–2 |
| `lmscanary_books-query-blue` | 119 | 0–0 | 0–0 |
| `lmscanary_books-query-green` | 119 | 2–2 | 2–2 |
| `lmscanary_mongo` | 119 | 1–1 | 1–1 |
| `lmscanary_postgres` | 119 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 119 | 1–1 | 1–1 |
| `lmscanary_traefik` | 119 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 244 | 244 | 100.00 | 11.15 | 25.23 |
