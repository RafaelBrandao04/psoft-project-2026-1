# Resumo de Execução — `20270101-144105_beta-success_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `beta-success` (rep. `1`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T14:41:05Z` |
| Commit / Branch | `f76d771f2ca6` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2791 | 9.33 | 6.72 | 9.77 | 12.76 | 217.07 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1739`, `4xx=1052`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 261 | 261 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T14:41:40.847Z` | `stage_set` | OFF v10: start of the progression |
| `2027-01-01T14:41:43.291Z` | `stage_applied` | OFF v10 on 2 query replicas in 1992 ms |
| `2027-01-01T14:41:45.893Z` | `audience_checked` | OFF: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T14:41:46.267Z` | `stage_set` | INTERNAL v11: progression OFF -> INTERNAL (criteria.env) |
| `2027-01-01T14:41:50.217Z` | `stage_applied` | INTERNAL v11 on 2 query replicas in 3632 ms |
| `2027-01-01T14:41:53.057Z` | `audience_checked` | INTERNAL: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T14:41:55.126Z` | `observation_started` | INTERNAL: 60 s |
| `2027-01-01T14:42:58.117Z` | `criteria_met` | INTERNAL: 124 requests and 36 answers (0.78 useful) of the internal cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2027-01-01T14:42:58.511Z` | `stage_set` | BETA v12: progression INTERNAL -> BETA (criteria.env) |
| `2027-01-01T14:43:02.694Z` | `stage_applied` | BETA v12 on 2 query replicas in 3673 ms |
| `2027-01-01T14:43:05.275Z` | `audience_checked` | BETA: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T14:43:07.274Z` | `observation_started` | BETA: 90 s |
| `2027-01-01T14:44:39.929Z` | `criteria_met` | BETA: 276 requests and 83 answers (0.80 useful) of the beta cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2027-01-01T14:44:40.299Z` | `stage_set` | GENERAL v13: progression BETA -> GENERAL (criteria.env) |
| `2027-01-01T14:44:44.649Z` | `stage_applied` | GENERAL v13 on 2 query replicas in 4059 ms |
| `2027-01-01T14:44:47.346Z` | `audience_checked` | GENERAL: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T14:44:49.330Z` | `observation_started` | GENERAL: 45 s |
| `2027-01-01T14:45:36.946Z` | `criteria_met` | GENERAL: 142 requests and 42 answers (0.83 useful) of the public cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2027-01-01T14:45:37.038Z` | `released` | GENERAL: every user sees related-books |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6-beta` | 145 | 1.56 | 2.40 | 2.93 | 22.28 | 24.10 |
| `lmscanary_authnusers.1.shqn30vj2rnrz6zaao1klc4xi` | 146 | 2.61 | 10.70 | 41.26 | 356.44 | 369.60 |
| `lmscanary_books-command-green.1.77cso0gilstujmtaacce2mno0` | 146 | 2.51 | 6.72 | 19.80 | 409.81 | 415.20 |
| `lmscanary_books-command-green.2.u8f33jf733dnr588mgepde3ni` | 146 | 2.83 | 6.86 | 30.28 | 405.96 | 413.00 |
| `lmscanary_books-query-green.1.vc8v8ts1meuq5yy3z0nxgjvju` | 146 | 3.91 | 10.73 | 28.39 | 312.60 | 319.30 |
| `lmscanary_books-query-green.2.pdumzn2453cg0cm3dvhs848tw` | 146 | 3.18 | 6.26 | 30.61 | 318.62 | 329.00 |
| `lmscanary_mongo.1.nujcra0o3wjcssf6w5c9p086g` | 146 | 9.95 | 45.00 | 66.28 | 87.73 | 198.30 |
| `lmscanary_postgres.1.ddt5b82cayefqe20v5zi12gvi` | 146 | 1.74 | 7.04 | 10.01 | 97.86 | 102.60 |
| `lmscanary_rabbitmq.1.w9etmtdejhfif2wb6kuhkzwpx` | 146 | 29.06 | 253.80 | 330.38 | 146.31 | 208.60 |
| `lmscanary_traefik.1.utdl5vc7kl32l060zg7di91rw` | 146 | 3.17 | 9.73 | 11.05 | 32.49 | 44.37 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 146 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 146 | 0–0 | 0–0 |
| `lmscanary_books-command-green` | 146 | 2–2 | 2–2 |
| `lmscanary_books-query-blue` | 146 | 0–0 | 0–0 |
| `lmscanary_books-query-green` | 146 | 2–2 | 2–2 |
| `lmscanary_mongo` | 146 | 1–1 | 1–1 |
| `lmscanary_postgres` | 146 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 146 | 1–1 | 1–1 |
| `lmscanary_traefik` | 146 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 300 | 300 | 100.00 | 9.77 | 25.16 |
