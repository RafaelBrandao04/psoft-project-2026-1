# Resumo de Execução — `20270101-151209_beta-success_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `beta-success` (rep. `2`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T15:12:09Z` |
| Commit / Branch | `f76d771f2ca6` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2768 | 9.33 | 6.66 | 9.19 | 10.98 | 213.54 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1734`, `4xx=1034`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 258 | 258 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T15:12:46.494Z` | `stage_set` | OFF v10: start of the progression |
| `2027-01-01T15:12:48.615Z` | `stage_applied` | OFF v10 on 2 query replicas in 1836 ms |
| `2027-01-01T15:12:51.250Z` | `audience_checked` | OFF: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T15:12:51.609Z` | `stage_set` | INTERNAL v11: progression OFF -> INTERNAL (criteria.env) |
| `2027-01-01T15:12:53.741Z` | `stage_applied` | INTERNAL v11 on 2 query replicas in 1786 ms |
| `2027-01-01T15:12:56.637Z` | `audience_checked` | INTERNAL: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T15:12:58.549Z` | `observation_started` | INTERNAL: 60 s |
| `2027-01-01T15:14:01.199Z` | `criteria_met` | INTERNAL: 124 requests and 37 answers (0.81 useful) of the internal cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2027-01-01T15:14:01.559Z` | `stage_set` | BETA v12: progression INTERNAL -> BETA (criteria.env) |
| `2027-01-01T15:14:05.522Z` | `stage_applied` | BETA v12 on 2 query replicas in 3576 ms |
| `2027-01-01T15:14:08.372Z` | `audience_checked` | BETA: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T15:14:10.373Z` | `observation_started` | BETA: 90 s |
| `2027-01-01T15:15:42.919Z` | `criteria_met` | BETA: 276 requests and 83 answers (0.81 useful) of the beta cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2027-01-01T15:15:43.411Z` | `stage_set` | GENERAL v13: progression BETA -> GENERAL (criteria.env) |
| `2027-01-01T15:15:47.461Z` | `stage_applied` | GENERAL v13 on 2 query replicas in 3863 ms |
| `2027-01-01T15:15:50.165Z` | `audience_checked` | GENERAL: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T15:15:52.046Z` | `observation_started` | GENERAL: 45 s |
| `2027-01-01T15:16:39.554Z` | `criteria_met` | GENERAL: 141 requests and 43 answers (0.84 useful) of the public cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2027-01-01T15:16:39.644Z` | `released` | GENERAL: every user sees related-books |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6-beta` | 143 | 1.63 | 2.56 | 3.31 | 22.11 | 24.34 |
| `lmscanary_authnusers.1.pnjoxvh9gadc090iwgcofgc43` | 145 | 2.61 | 9.47 | 32.38 | 356.71 | 361.90 |
| `lmscanary_books-command-green.1.psb5h32wbttbqsvcr2hkgmn9f` | 145 | 2.68 | 7.76 | 26.01 | 395.70 | 399.60 |
| `lmscanary_books-command-green.2.ku92hv958fj34vnkjt6c1rvl0` | 145 | 2.32 | 6.97 | 10.51 | 394.26 | 400.80 |
| `lmscanary_books-query-green.1.bpzvb3csjzwb0xm427bwxj28t` | 145 | 3.34 | 9.18 | 19.57 | 311.39 | 316.20 |
| `lmscanary_books-query-green.2.uwoad3x0c6ni82ct2e7vmjye4` | 145 | 3.34 | 7.51 | 28.42 | 313.40 | 320.50 |
| `lmscanary_mongo.1.1tvj2a5x5dm0f1x0zh31f4tsz` | 145 | 9.41 | 45.20 | 57.42 | 88.19 | 199.20 |
| `lmscanary_postgres.1.2to6fkfv93ht9y1ib05mjhgvk` | 145 | 1.79 | 6.71 | 10.67 | 98.97 | 106.50 |
| `lmscanary_rabbitmq.1.lqi4dkdw0h8tusl9z7rwycszg` | 145 | 26.06 | 247.27 | 310.30 | 152.99 | 215.70 |
| `lmscanary_traefik.1.apttnedxw86hl5fjex1sugnbf` | 145 | 3.08 | 9.23 | 13.27 | 32.54 | 47.79 |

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
| `gateway` | `http://localhost:8190/ping` | 298 | 298 | 100.00 | 11.54 | 26.27 |
