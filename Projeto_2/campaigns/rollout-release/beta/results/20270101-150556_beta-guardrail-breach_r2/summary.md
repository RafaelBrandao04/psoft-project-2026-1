# Resumo de Execução — `20270101-150640_beta-guardrail-breach_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `beta-guardrail-breach` (rep. `2`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T15:06:40Z` |
| Commit / Branch | `f76d771f2ca6` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2197 | 8.84 | 6.09 | 9.97 | 12.52 | 26.77 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=933`, `4xx=1264`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.909 % (`4xx inesperados=2`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 208 | 208 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T15:07:15.836Z` | `stage_set` | OFF v5: start of the progression |
| `2027-01-01T15:07:19.731Z` | `stage_applied` | OFF v5 on 2 query replicas in 3601 ms |
| `2027-01-01T15:07:22.321Z` | `audience_checked` | OFF: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T15:07:22.734Z` | `stage_set` | INTERNAL v6: progression OFF -> INTERNAL (criteria.env) |
| `2027-01-01T15:07:26.873Z` | `stage_applied` | INTERNAL v6 on 2 query replicas in 3843 ms |
| `2027-01-01T15:07:29.480Z` | `audience_checked` | INTERNAL: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T15:07:31.394Z` | `observation_started` | INTERNAL: 60 s |
| `2027-01-01T15:08:33.911Z` | `criteria_met` | INTERNAL: 123 requests and 36 answers (0.78 useful) of the internal cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2027-01-01T15:08:34.321Z` | `stage_set` | BETA v7: progression INTERNAL -> BETA (criteria.env) |
| `2027-01-01T15:08:36.474Z` | `stage_applied` | BETA v7 on 2 query replicas in 1899 ms |
| `2027-01-01T15:08:39.139Z` | `audience_checked` | BETA: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T15:08:41.229Z` | `observation_started` | BETA: 90 s |
| `2027-01-01T15:10:13.899Z` | `guardrail_broken` | BETA: p95 5 ms > 1 ms |
| `2027-01-01T15:10:14.292Z` | `stage_set` | INTERNAL v8: reduced: p95 5 ms > 1 ms |
| `2027-01-01T15:10:18.339Z` | `stage_applied` | INTERNAL v8 on 2 query replicas in 3732 ms |
| `2027-01-01T15:10:20.932Z` | `audience_checked` | INTERNAL: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T15:10:21.038Z` | `stage_reduced` | back to INTERNAL in 7032 ms (all query replicas) |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6-beta` | 120 | 1.56 | 2.44 | 2.87 | 22.28 | 24.46 |
| `lmscanary_authnusers.1.pnjoxvh9gadc090iwgcofgc43` | 122 | 3.06 | 11.31 | 47.52 | 352.76 | 358.20 |
| `lmscanary_books-command-green.1.psb5h32wbttbqsvcr2hkgmn9f` | 122 | 2.48 | 7.08 | 18.88 | 389.15 | 397.00 |
| `lmscanary_books-command-green.2.ku92hv958fj34vnkjt6c1rvl0` | 122 | 2.63 | 6.86 | 32.50 | 387.83 | 395.50 |
| `lmscanary_books-query-green.1.bpzvb3csjzwb0xm427bwxj28t` | 122 | 3.49 | 9.18 | 27.32 | 307.28 | 312.80 |
| `lmscanary_books-query-green.2.uwoad3x0c6ni82ct2e7vmjye4` | 122 | 4.03 | 12.56 | 29.42 | 310.46 | 316.60 |
| `lmscanary_mongo.1.1tvj2a5x5dm0f1x0zh31f4tsz` | 122 | 9.78 | 46.30 | 52.49 | 89.16 | 198.80 |
| `lmscanary_postgres.1.2to6fkfv93ht9y1ib05mjhgvk` | 122 | 1.55 | 6.47 | 7.81 | 99.02 | 104.10 |
| `lmscanary_rabbitmq.1.lqi4dkdw0h8tusl9z7rwycszg` | 122 | 26.00 | 252.31 | 297.16 | 153.78 | 218.00 |
| `lmscanary_traefik.1.apttnedxw86hl5fjex1sugnbf` | 122 | 3.11 | 9.56 | 12.07 | 32.24 | 45.70 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 122 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 122 | 0–0 | 0–0 |
| `lmscanary_books-command-green` | 122 | 2–2 | 2–2 |
| `lmscanary_books-query-blue` | 122 | 0–0 | 0–0 |
| `lmscanary_books-query-green` | 122 | 2–2 | 2–2 |
| `lmscanary_mongo` | 122 | 1–1 | 1–1 |
| `lmscanary_postgres` | 122 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 122 | 1–1 | 1–1 |
| `lmscanary_traefik` | 122 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 250 | 250 | 100.00 | 10.68 | 24.84 |
