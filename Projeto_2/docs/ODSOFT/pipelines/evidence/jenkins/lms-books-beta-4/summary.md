# Resumo de Execução — `20261228-160810_beta-success_r4`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `beta-success` (rep. `4`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T16:08:10Z` |
| Commit / Branch | `c0c29b8edfd9` (`HEAD`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2753 | 9.33 | 8.94 | 16.47 | 22.33 | 54.88 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1724`, `4xx=1029`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 257 | 257 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T16:08:46.106Z` | `stage_set` | OFF v1: start of the progression |
| `2026-12-28T16:08:47.942Z` | `stage_applied` | OFF v1 on 2 query replicas in 1793 ms |
| `2026-12-28T16:08:51.082Z` | `audience_checked` | OFF: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T16:08:51.579Z` | `stage_set` | INTERNAL v2: progression OFF -> INTERNAL (criteria.env) |
| `2026-12-28T16:08:53.404Z` | `stage_applied` | INTERNAL v2 on 2 query replicas in 1800 ms |
| `2026-12-28T16:08:56.147Z` | `audience_checked` | INTERNAL: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T16:08:58.202Z` | `observation_started` | INTERNAL: 60 s |
| `2026-12-28T16:10:00.697Z` | `criteria_met` | INTERNAL: 123 requests and 36 answers (0.83 useful) of the internal cohort, p95 10 ms, error rate 0.0000, no leaks |
| `2026-12-28T16:10:01.068Z` | `stage_set` | BETA v3: progression INTERNAL -> BETA (criteria.env) |
| `2026-12-28T16:10:04.463Z` | `stage_applied` | BETA v3 on 2 query replicas in 3279 ms |
| `2026-12-28T16:10:07.405Z` | `audience_checked` | BETA: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T16:10:09.283Z` | `observation_started` | BETA: 90 s |
| `2026-12-28T16:11:41.962Z` | `criteria_met` | BETA: 277 requests and 82 answers (0.82 useful) of the beta cohort, p95 10 ms, error rate 0.0000, no leaks |
| `2026-12-28T16:11:42.484Z` | `stage_set` | GENERAL v4: progression BETA -> GENERAL (criteria.env) |
| `2026-12-28T16:11:46.127Z` | `stage_applied` | GENERAL v4 on 2 query replicas in 3530 ms |
| `2026-12-28T16:11:48.919Z` | `audience_checked` | GENERAL: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T16:11:50.786Z` | `observation_started` | GENERAL: 45 s |
| `2026-12-28T16:12:38.239Z` | `criteria_met` | GENERAL: 140 requests and 42 answers (0.86 useful) of the public cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2026-12-28T16:12:38.328Z` | `released` | GENERAL: every user sees related-books |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6-beta` | 143 | 2.01 | 2.79 | 32.16 | 33.87 | 36.27 |
| `lmscanary_authnusers.1.m3bvfog1gtswiaor4779vhjiw` | 144 | 3.69 | 14.55 | 51.07 | 333.29 | 337.90 |
| `lmscanary_books-command-blue.1.tlmj7lf9cecogufvqhous1tmk` | 144 | 3.84 | 8.46 | 20.51 | 380.37 | 389.40 |
| `lmscanary_books-command-blue.2.a8jixm2pzoonf6rk8j67guiu7` | 144 | 3.70 | 8.95 | 21.55 | 366.79 | 378.00 |
| `lmscanary_books-query-blue.1.j3n549ofpnarig4087ycdet3o` | 144 | 6.56 | 14.60 | 24.42 | 298.49 | 307.90 |
| `lmscanary_books-query-blue.2.66c40c7c5z6fk32hrza0pywlr` | 144 | 6.20 | 15.04 | 21.62 | 292.62 | 302.60 |
| `lmscanary_mongo.1.ytjd28t4ag5hur2rb0tugolt4` | 144 | 11.25 | 53.77 | 59.49 | 101.70 | 208.90 |
| `lmscanary_postgres.1.21b47zc6doyo71ab3jqh3b4uy` | 144 | 1.91 | 7.64 | 8.89 | 109.34 | 116.80 |
| `lmscanary_rabbitmq.1.4vnm3pz1zb7be0dshlm10xsr1` | 144 | 34.36 | 277.33 | 344.88 | 150.96 | 216.00 |
| `lmscanary_traefik.1.qs9g49prksd8j5jl1h9xyayfk` | 144 | 3.38 | 10.00 | 13.11 | 30.69 | 47.30 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 144 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 144 | 2–2 | 2–2 |
| `lmscanary_books-command-green` | 144 | 0–0 | 0–0 |
| `lmscanary_books-query-blue` | 144 | 2–2 | 2–2 |
| `lmscanary_books-query-green` | 144 | 0–0 | 0–0 |
| `lmscanary_mongo` | 144 | 1–1 | 1–1 |
| `lmscanary_postgres` | 144 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 144 | 1–1 | 1–1 |
| `lmscanary_traefik` | 144 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 297 | 297 | 100.00 | 8.77 | 31.00 |
