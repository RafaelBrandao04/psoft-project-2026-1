# Resumo de Execução — `20270101-150117_beta-low-usage_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `beta-low-usage` (rep. `2`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T15:01:17Z` |
| Commit / Branch | `f76d771f2ca6` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1365 | 5.61 | 6.39 | 10.95 | 14.64 | 34.04 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=544`, `4xx=821`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 203 | 203 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T15:01:52.604Z` | `stage_set` | OFF v1: start of the progression |
| `2027-01-01T15:01:56.580Z` | `stage_applied` | OFF v1 on 2 query replicas in 3802 ms |
| `2027-01-01T15:01:59.395Z` | `audience_checked` | OFF: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T15:01:59.815Z` | `stage_set` | INTERNAL v2: progression OFF -> INTERNAL (criteria.env) |
| `2027-01-01T15:02:03.784Z` | `stage_applied` | INTERNAL v2 on 2 query replicas in 3637 ms |
| `2027-01-01T15:02:06.397Z` | `audience_checked` | INTERNAL: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T15:02:08.573Z` | `observation_started` | INTERNAL: 60 s |
| `2027-01-01T15:03:11.260Z` | `criteria_met` | INTERNAL: 124 requests and 36 answers (0.78 useful) of the internal cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2027-01-01T15:03:11.727Z` | `stage_set` | BETA v3: progression INTERNAL -> BETA (criteria.env) |
| `2027-01-01T15:03:15.575Z` | `stage_applied` | BETA v3 on 2 query replicas in 3589 ms |
| `2027-01-01T15:03:18.246Z` | `audience_checked` | BETA: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T15:03:20.230Z` | `observation_started` | BETA: 90 s |
| `2027-01-01T15:04:52.841Z` | `held` | BETA kept: 10 requests of the beta cohort < 40;3 feedback answers of the beta cohort < 8;useful ratio 0.33 < 0.6 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6-beta` | 118 | 1.37 | 2.15 | 3.46 | 19.92 | 23.19 |
| `lmscanary_authnusers.1.pnjoxvh9gadc090iwgcofgc43` | 119 | 2.55 | 12.02 | 45.38 | 347.50 | 354.10 |
| `lmscanary_books-command-green.1.psb5h32wbttbqsvcr2hkgmn9f` | 119 | 2.09 | 6.15 | 9.52 | 381.92 | 388.40 |
| `lmscanary_books-command-green.2.ku92hv958fj34vnkjt6c1rvl0` | 119 | 2.05 | 5.49 | 16.88 | 380.35 | 386.30 |
| `lmscanary_books-query-green.1.bpzvb3csjzwb0xm427bwxj28t` | 119 | 3.26 | 10.54 | 17.53 | 302.90 | 313.50 |
| `lmscanary_books-query-green.2.uwoad3x0c6ni82ct2e7vmjye4` | 119 | 3.19 | 8.56 | 18.69 | 305.69 | 316.60 |
| `lmscanary_mongo.1.1tvj2a5x5dm0f1x0zh31f4tsz` | 119 | 8.97 | 44.87 | 50.76 | 86.21 | 195.90 |
| `lmscanary_postgres.1.2to6fkfv93ht9y1ib05mjhgvk` | 119 | 1.70 | 6.50 | 7.30 | 99.05 | 105.20 |
| `lmscanary_rabbitmq.1.lqi4dkdw0h8tusl9z7rwycszg` | 119 | 26.91 | 244.05 | 286.69 | 153.52 | 216.10 |
| `lmscanary_traefik.1.apttnedxw86hl5fjex1sugnbf` | 119 | 2.71 | 8.82 | 14.02 | 31.19 | 46.67 |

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
| `gateway` | `http://localhost:8190/ping` | 244 | 244 | 100.00 | 10.91 | 25.22 |
