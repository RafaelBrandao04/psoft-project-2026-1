# Resumo de Execução — `20261228-161351_beta-low-usage_r5`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `beta-low-usage` (rep. `5`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T16:13:51Z` |
| Commit / Branch | `c0c29b8edfd9` (`HEAD`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1355 | 5.61 | 6.16 | 10.92 | 13.58 | 22.11 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=538`, `4xx=817`, `5xx=0`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 200 | 200 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T16:14:27.333Z` | `stage_set` | OFF v6: start of the progression |
| `2026-12-28T16:14:30.719Z` | `stage_applied` | OFF v6 on 2 query replicas in 3312 ms |
| `2026-12-28T16:14:33.545Z` | `audience_checked` | OFF: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T16:14:34.024Z` | `stage_set` | INTERNAL v7: progression OFF -> INTERNAL (criteria.env) |
| `2026-12-28T16:14:37.593Z` | `stage_applied` | INTERNAL v7 on 2 query replicas in 3410 ms |
| `2026-12-28T16:14:40.302Z` | `audience_checked` | INTERNAL: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T16:14:42.196Z` | `observation_started` | INTERNAL: 60 s |
| `2026-12-28T16:15:44.560Z` | `criteria_met` | INTERNAL: 123 requests and 37 answers (0.78 useful) of the internal cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2026-12-28T16:15:44.932Z` | `stage_set` | BETA v8: progression INTERNAL -> BETA (criteria.env) |
| `2026-12-28T16:15:48.540Z` | `stage_applied` | BETA v8 on 2 query replicas in 3309 ms |
| `2026-12-28T16:15:51.321Z` | `audience_checked` | BETA: 26 answers as expected (inclusion and exclusion) |
| `2026-12-28T16:15:53.121Z` | `observation_started` | BETA: 90 s |
| `2026-12-28T16:17:25.696Z` | `held` | BETA kept: 9 requests of the beta cohort < 40;3 feedback answers of the beta cohort < 8;useful ratio 0.33 < 0.6 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6-beta` | 117 | 1.47 | 2.36 | 2.91 | 20.16 | 22.81 |
| `lmscanary_authnusers.1.m3bvfog1gtswiaor4779vhjiw` | 118 | 3.08 | 11.47 | 53.70 | 340.68 | 347.10 |
| `lmscanary_books-command-blue.1.tlmj7lf9cecogufvqhous1tmk` | 118 | 2.45 | 9.21 | 17.76 | 391.36 | 395.30 |
| `lmscanary_books-command-blue.2.a8jixm2pzoonf6rk8j67guiu7` | 118 | 2.43 | 8.27 | 29.55 | 378.23 | 382.30 |
| `lmscanary_books-query-blue.1.j3n549ofpnarig4087ycdet3o` | 118 | 3.36 | 7.16 | 40.01 | 306.86 | 318.30 |
| `lmscanary_books-query-blue.2.66c40c7c5z6fk32hrza0pywlr` | 118 | 3.35 | 7.86 | 49.52 | 301.30 | 307.10 |
| `lmscanary_mongo.1.ytjd28t4ag5hur2rb0tugolt4` | 118 | 9.62 | 49.30 | 59.89 | 100.27 | 208.60 |
| `lmscanary_postgres.1.21b47zc6doyo71ab3jqh3b4uy` | 118 | 1.73 | 7.16 | 7.92 | 110.81 | 114.90 |
| `lmscanary_rabbitmq.1.4vnm3pz1zb7be0dshlm10xsr1` | 118 | 33.89 | 283.51 | 354.19 | 153.01 | 219.00 |
| `lmscanary_traefik.1.qs9g49prksd8j5jl1h9xyayfk` | 118 | 2.98 | 9.78 | 13.09 | 32.99 | 46.50 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 118 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 118 | 2–2 | 2–2 |
| `lmscanary_books-command-green` | 118 | 0–0 | 0–0 |
| `lmscanary_books-query-blue` | 118 | 2–2 | 2–2 |
| `lmscanary_books-query-green` | 118 | 0–0 | 0–0 |
| `lmscanary_mongo` | 118 | 1–1 | 1–1 |
| `lmscanary_postgres` | 118 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 118 | 1–1 | 1–1 |
| `lmscanary_traefik` | 118 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 243 | 243 | 100.00 | 7.04 | 31.00 |
