# Resumo de Execução — `20270101-141731_canary-induced-failure_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `canary-induced-failure` (rep. `1`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T14:17:31Z` |
| Commit / Branch | `f76d771f2ca6` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1101 | 9.99 | 8.50 | 29.31 | 51.37 | 88.38 | 0.363 | 100.000 | 99.64 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1097`, `4xx=4`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.637 % (`4xx inesperados=4`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 111 | 111 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 1.2 | events.csv |
| TTR | 11.2 | events.csv |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T14:18:04.764Z` | `canary_started` | 2.0.2-2976eaf on green, live 2.0.2-fe3eee9 |
| `2027-01-01T14:18:38.907Z` | `candidate_ready` | 2 replicas per role UP in Traefik |
| `2027-01-01T14:18:41.821Z` | `fault_injected` | candidate with SERVER_MAXHTTPREQUESTHEADERSIZE exposed to 10 % |
| `2027-01-01T14:18:41.914Z` | `step_10` | 10 % of the requests on green |
| `2027-01-01T14:18:43.071Z` | `fault_detected` | release validation failed at 10 % |
| `2027-01-01T14:18:43.827Z` | `exposure_withdrawn` | weights 100 % blue (2.0.2-fe3eee9) |
| `2027-01-01T14:18:53.020Z` | `recovered` | 100 % on blue: no requests on the candidate since +4 s, live release validated |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6` | 51 | 2.36 | 3.31 | 4.27 | 20.47 | 23.09 |
| `lmscanary_authnusers.1.shqn30vj2rnrz6zaao1klc4xi` | 53 | 3.16 | 11.45 | 17.90 | 330.21 | 333.50 |
| `lmscanary_books-command-blue.1.sqatbrrlhlefwib9snkcjf26d` | 53 | 4.71 | 11.72 | 13.89 | 376.27 | 383.00 |
| `lmscanary_books-command-blue.2.ym9ryusl3apje44e0x017vhvj` | 53 | 4.86 | 12.19 | 19.91 | 373.98 | 379.00 |
| `lmscanary_books-command-green.1.1bvzwjyg5olb2dglgngfinkv5` | 23 | 126.08 | 336.66 | 350.32 | 308.69 | 372.20 |
| `lmscanary_books-command-green.2.rutshtfvexjz79ufjbcd7kkh7` | 23 | 133.74 | 335.20 | 367.53 | 305.57 | 365.20 |
| `lmscanary_books-query-blue.1.qg509ix0onjbtpvtutb2uexbe` | 53 | 7.64 | 19.23 | 56.41 | 296.73 | 307.50 |
| `lmscanary_books-query-blue.2.zkblzcubiird1bwt5t4jjr2bt` | 53 | 7.38 | 14.74 | 49.37 | 301.69 | 307.70 |
| `lmscanary_books-query-green.1.n5u48haurhft2owgxs6kzr5mh` | 23 | 100.49 | 291.33 | 301.17 | 235.94 | 263.90 |
| `lmscanary_books-query-green.2.484soyyyfewvzraddd872tqi8` | 23 | 112.61 | 368.14 | 379.26 | 245.06 | 285.60 |
| `lmscanary_mongo.1.nujcra0o3wjcssf6w5c9p086g` | 53 | 12.06 | 52.15 | 92.31 | 86.19 | 197.40 |
| `lmscanary_postgres.1.ddt5b82cayefqe20v5zi12gvi` | 53 | 2.49 | 10.15 | 14.54 | 108.91 | 134.30 |
| `lmscanary_rabbitmq.1.w9etmtdejhfif2wb6kuhkzwpx` | 53 | 10.52 | 66.92 | 186.27 | 143.25 | 203.00 |
| `lmscanary_traefik.1.utdl5vc7kl32l060zg7di91rw` | 53 | 4.38 | 10.16 | 18.09 | 27.66 | 37.99 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 53 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 53 | 2–2 | 2–2 |
| `lmscanary_books-command-green` | 53 | 0–2 | 0–2 |
| `lmscanary_books-query-blue` | 53 | 2–2 | 2–2 |
| `lmscanary_books-query-green` | 53 | 0–2 | 0–2 |
| `lmscanary_mongo` | 53 | 1–1 | 1–1 |
| `lmscanary_postgres` | 53 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 53 | 1–1 | 1–1 |
| `lmscanary_traefik` | 53 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 111 | 111 | 100.00 | 11.12 | 25.97 |
