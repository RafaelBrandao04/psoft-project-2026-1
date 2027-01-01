# Resumo de Execução — `20270101-143013_beta-low-usage_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `beta-low-usage` (rep. `1`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T14:30:13Z` |
| Commit / Branch | `f76d771f2ca6` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1359 | 5.61 | 6.41 | 11.62 | 16.49 | 32.76 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=544`, `4xx=815`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 204 | 204 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T14:30:49.131Z` | `stage_set` | OFF v1: start of the progression |
| `2027-01-01T14:30:51.311Z` | `stage_applied` | OFF v1 on 2 query replicas in 1903 ms |
| `2027-01-01T14:30:54.104Z` | `audience_checked` | OFF: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T14:30:54.481Z` | `stage_set` | INTERNAL v2: progression OFF -> INTERNAL (criteria.env) |
| `2027-01-01T14:30:58.762Z` | `stage_applied` | INTERNAL v2 on 2 query replicas in 3967 ms |
| `2027-01-01T14:31:01.404Z` | `audience_checked` | INTERNAL: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T14:31:03.607Z` | `observation_started` | INTERNAL: 60 s |
| `2027-01-01T14:32:06.361Z` | `criteria_met` | INTERNAL: 124 requests and 36 answers (0.78 useful) of the internal cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2027-01-01T14:32:06.749Z` | `stage_set` | BETA v3: progression INTERNAL -> BETA (criteria.env) |
| `2027-01-01T14:32:10.974Z` | `stage_applied` | BETA v3 on 2 query replicas in 3772 ms |
| `2027-01-01T14:32:13.743Z` | `audience_checked` | BETA: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T14:32:15.672Z` | `observation_started` | BETA: 90 s |
| `2027-01-01T14:33:48.299Z` | `held` | BETA kept: 10 requests of the beta cohort < 40;3 feedback answers of the beta cohort < 8;useful ratio 0.33 < 0.6 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6-beta` | 117 | 1.44 | 2.14 | 2.75 | 19.94 | 22.13 |
| `lmscanary_authnusers.1.shqn30vj2rnrz6zaao1klc4xi` | 118 | 2.96 | 14.08 | 43.26 | 346.01 | 351.90 |
| `lmscanary_books-command-green.1.77cso0gilstujmtaacce2mno0` | 118 | 2.01 | 5.79 | 15.29 | 394.81 | 401.00 |
| `lmscanary_books-command-green.2.u8f33jf733dnr588mgepde3ni` | 118 | 2.25 | 6.82 | 11.91 | 393.06 | 400.50 |
| `lmscanary_books-query-green.1.vc8v8ts1meuq5yy3z0nxgjvju` | 118 | 3.46 | 11.90 | 15.70 | 304.01 | 310.50 |
| `lmscanary_books-query-green.2.pdumzn2453cg0cm3dvhs848tw` | 118 | 3.68 | 10.83 | 22.98 | 310.87 | 317.10 |
| `lmscanary_mongo.1.nujcra0o3wjcssf6w5c9p086g` | 118 | 9.70 | 45.46 | 57.85 | 85.34 | 195.30 |
| `lmscanary_postgres.1.ddt5b82cayefqe20v5zi12gvi` | 118 | 1.70 | 6.78 | 7.80 | 97.92 | 102.50 |
| `lmscanary_rabbitmq.1.w9etmtdejhfif2wb6kuhkzwpx` | 118 | 30.08 | 254.51 | 294.02 | 145.79 | 207.70 |
| `lmscanary_traefik.1.utdl5vc7kl32l060zg7di91rw` | 118 | 2.72 | 8.90 | 10.56 | 31.73 | 43.50 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 118 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 118 | 0–0 | 0–0 |
| `lmscanary_books-command-green` | 118 | 2–2 | 2–2 |
| `lmscanary_books-query-blue` | 118 | 0–0 | 0–0 |
| `lmscanary_books-query-green` | 118 | 2–2 | 2–2 |
| `lmscanary_mongo` | 118 | 1–1 | 1–1 |
| `lmscanary_postgres` | 118 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 118 | 1–1 | 1–1 |
| `lmscanary_traefik` | 118 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 243 | 243 | 100.00 | 10.64 | 24.83 |
