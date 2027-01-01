# Resumo de Execução — `20270101-143534_beta-guardrail-breach_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `beta-guardrail-breach` (rep. `1`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T14:35:34Z` |
| Commit / Branch | `f76d771f2ca6` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2224 | 8.85 | 6.11 | 10.25 | 13.70 | 22.89 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=943`, `4xx=1281`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.865 % (`4xx inesperados=3`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 211 | 211 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T14:36:09.764Z` | `stage_set` | OFF v5: start of the progression |
| `2027-01-01T14:36:14.008Z` | `stage_applied` | OFF v5 on 2 query replicas in 3787 ms |
| `2027-01-01T14:36:16.670Z` | `audience_checked` | OFF: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T14:36:17.083Z` | `stage_set` | INTERNAL v6: progression OFF -> INTERNAL (criteria.env) |
| `2027-01-01T14:36:21.031Z` | `stage_applied` | INTERNAL v6 on 2 query replicas in 3623 ms |
| `2027-01-01T14:36:23.798Z` | `audience_checked` | INTERNAL: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T14:36:25.880Z` | `observation_started` | INTERNAL: 60 s |
| `2027-01-01T14:37:28.797Z` | `criteria_met` | INTERNAL: 125 requests and 36 answers (0.78 useful) of the internal cohort, p95 5 ms, error rate 0.0000, no leaks |
| `2027-01-01T14:37:29.162Z` | `stage_set` | BETA v7: progression INTERNAL -> BETA (criteria.env) |
| `2027-01-01T14:37:33.270Z` | `stage_applied` | BETA v7 on 2 query replicas in 3700 ms |
| `2027-01-01T14:37:36.024Z` | `audience_checked` | BETA: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T14:37:38.019Z` | `observation_started` | BETA: 90 s |
| `2027-01-01T14:39:10.554Z` | `guardrail_broken` | BETA: p95 5 ms > 1 ms |
| `2027-01-01T14:39:11.005Z` | `stage_set` | INTERNAL v8: reduced: p95 5 ms > 1 ms |
| `2027-01-01T14:39:15.111Z` | `stage_applied` | INTERNAL v8 on 2 query replicas in 3817 ms |
| `2027-01-01T14:39:17.838Z` | `audience_checked` | INTERNAL: 26 answers as expected (inclusion and exclusion) |
| `2027-01-01T14:39:17.954Z` | `stage_reduced` | back to INTERNAL in 7290 ms (all query replicas) |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6-beta` | 121 | 1.56 | 2.56 | 2.84 | 21.98 | 24.08 |
| `lmscanary_authnusers.1.shqn30vj2rnrz6zaao1klc4xi` | 123 | 2.82 | 12.80 | 37.47 | 352.60 | 358.10 |
| `lmscanary_books-command-green.1.77cso0gilstujmtaacce2mno0` | 123 | 2.68 | 7.48 | 23.59 | 402.39 | 408.00 |
| `lmscanary_books-command-green.2.u8f33jf733dnr588mgepde3ni` | 123 | 2.32 | 5.94 | 17.00 | 399.29 | 406.10 |
| `lmscanary_books-query-green.1.vc8v8ts1meuq5yy3z0nxgjvju` | 123 | 4.07 | 8.70 | 48.88 | 308.63 | 312.00 |
| `lmscanary_books-query-green.2.pdumzn2453cg0cm3dvhs848tw` | 123 | 4.15 | 9.28 | 47.74 | 315.88 | 318.30 |
| `lmscanary_mongo.1.nujcra0o3wjcssf6w5c9p086g` | 123 | 9.83 | 45.50 | 53.80 | 88.58 | 199.00 |
| `lmscanary_postgres.1.ddt5b82cayefqe20v5zi12gvi` | 123 | 1.73 | 6.59 | 8.96 | 97.95 | 102.80 |
| `lmscanary_rabbitmq.1.w9etmtdejhfif2wb6kuhkzwpx` | 123 | 27.07 | 222.15 | 343.17 | 146.06 | 207.90 |
| `lmscanary_traefik.1.utdl5vc7kl32l060zg7di91rw` | 123 | 3.11 | 9.13 | 13.92 | 31.98 | 44.33 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 123 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 123 | 0–0 | 0–0 |
| `lmscanary_books-command-green` | 123 | 2–2 | 2–2 |
| `lmscanary_books-query-blue` | 123 | 0–0 | 0–0 |
| `lmscanary_books-query-green` | 123 | 2–2 | 2–2 |
| `lmscanary_mongo` | 123 | 1–1 | 1–1 |
| `lmscanary_postgres` | 123 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 123 | 1–1 | 1–1 |
| `lmscanary_traefik` | 123 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 252 | 252 | 100.00 | 11.69 | 25.95 |
