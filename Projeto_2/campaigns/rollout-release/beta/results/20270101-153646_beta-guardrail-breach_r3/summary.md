# Resumo de Execução — `20270101-153730_beta-guardrail-breach_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `beta-guardrail-breach` (rep. `3`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T15:37:30Z` |
| Commit / Branch | `f76d771f2ca6` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2202 | 8.85 | 6.13 | 10.02 | 12.63 | 31.65 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=940`, `4xx=1262`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.955 % (`4xx inesperados=1`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 210 | 210 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T15:38:05.281Z` | `stage_set` | OFF v5: start of the progression |
| `2027-01-01T15:38:07.551Z` | `stage_applied` | OFF v5 on 2 query replicas in 1986 ms |
| `2027-01-01T15:38:10.163Z` | `audience_checked` | OFF: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T15:38:10.571Z` | `stage_set` | INTERNAL v6: progression OFF -> INTERNAL (criteria.env) |
| `2027-01-01T15:38:14.532Z` | `stage_applied` | INTERNAL v6 on 2 query replicas in 3653 ms |
| `2027-01-01T15:38:17.389Z` | `audience_checked` | INTERNAL: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T15:38:19.437Z` | `observation_started` | INTERNAL: 60 s |
| `2027-01-01T15:39:22.142Z` | `criteria_met` | INTERNAL: 125 requests and 36 answers (0.78 useful) of the internal cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2027-01-01T15:39:22.570Z` | `stage_set` | BETA v7: progression INTERNAL -> BETA (criteria.env) |
| `2027-01-01T15:39:26.551Z` | `stage_applied` | BETA v7 on 2 query replicas in 3608 ms |
| `2027-01-01T15:39:29.215Z` | `audience_checked` | BETA: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T15:39:31.171Z` | `observation_started` | BETA: 90 s |
| `2027-01-01T15:41:03.756Z` | `guardrail_broken` | BETA: p95 5 ms > 1 ms |
| `2027-01-01T15:41:04.179Z` | `stage_set` | INTERNAL v8: reduced: p95 5 ms > 1 ms |
| `2027-01-01T15:41:08.251Z` | `stage_applied` | INTERNAL v8 on 2 query replicas in 3798 ms |
| `2027-01-01T15:41:10.891Z` | `audience_checked` | INTERNAL: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T15:41:11.000Z` | `stage_reduced` | back to INTERNAL in 7134 ms (all query replicas) |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6-beta` | 120 | 1.50 | 2.23 | 2.66 | 22.00 | 24.78 |
| `lmscanary_authnusers.1.8wox3v9mf2mrwul79roh0hdjn` | 121 | 2.70 | 10.38 | 45.28 | 356.65 | 361.30 |
| `lmscanary_books-command-green.1.o2bw0t436k0ksrwz72iwroirq` | 121 | 2.28 | 6.48 | 16.28 | 402.54 | 407.70 |
| `lmscanary_books-command-green.2.9274ct5msomeh3dil9458yf8n` | 121 | 2.16 | 6.45 | 13.93 | 404.25 | 410.60 |
| `lmscanary_books-query-green.1.ufit8mz6yuo5b2pwkrlbi2yj2` | 121 | 4.06 | 8.52 | 53.24 | 316.50 | 322.80 |
| `lmscanary_books-query-green.2.j4wjfgjc4jvoppdcwx45xj02n` | 121 | 4.39 | 10.56 | 52.15 | 309.00 | 315.00 |
| `lmscanary_mongo.1.r6tyc837z7unyhe18n23hn4xc` | 121 | 9.47 | 44.86 | 51.41 | 85.97 | 196.30 |
| `lmscanary_postgres.1.439mkjy7xd9wntcldg10gthd9` | 121 | 1.58 | 6.45 | 6.91 | 102.18 | 106.50 |
| `lmscanary_rabbitmq.1.kw4cpu397ddbhwb60y2m7q641` | 121 | 27.13 | 250.59 | 315.80 | 147.43 | 211.70 |
| `lmscanary_traefik.1.387wu5kfn4og3983fj28rcbn9` | 121 | 3.01 | 8.97 | 13.33 | 36.13 | 48.04 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 121 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 121 | 0–0 | 0–0 |
| `lmscanary_books-command-green` | 121 | 2–2 | 2–2 |
| `lmscanary_books-query-blue` | 121 | 0–0 | 0–0 |
| `lmscanary_books-query-green` | 121 | 2–2 | 2–2 |
| `lmscanary_mongo` | 121 | 1–1 | 1–1 |
| `lmscanary_postgres` | 121 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 121 | 1–1 | 1–1 |
| `lmscanary_traefik` | 121 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 250 | 250 | 100.00 | 11.21 | 26.07 |
