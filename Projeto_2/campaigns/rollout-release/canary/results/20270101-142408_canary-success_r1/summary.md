# Resumo de Execução — `20270101-142440_canary-success_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `canary-success` (rep. `1`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T14:24:40Z` |
| Commit / Branch | `f76d771f2ca6` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2520 | 10.00 | 7.32 | 19.86 | 31.80 | 135.71 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=2520`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 253 | 253 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T14:25:14.225Z` | `canary_started` | 2.0.2-2976eaf on green, live 2.0.2-fe3eee9 |
| `2027-01-01T14:25:47.497Z` | `candidate_ready` | 2 replicas per role UP in Traefik |
| `2027-01-01T14:25:50.614Z` | `step_10` | 10 % of the requests on green |
| `2027-01-01T14:26:27.142Z` | `step_25` | 25 % of the requests on green |
| `2027-01-01T14:27:02.863Z` | `step_50` | 50 % of the requests on green |
| `2027-01-01T14:27:38.763Z` | `step_100` | 100 % of the requests on green |
| `2027-01-01T14:28:24.505Z` | `promoted` | 2.0.2-2976eaf live on green; 2.0.2-fe3eee9 scaled to 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6` | 120 | 2.25 | 3.66 | 5.21 | 21.58 | 23.57 |
| `lmscanary_authnusers.1.shqn30vj2rnrz6zaao1klc4xi` | 121 | 2.11 | 7.48 | 27.14 | 337.34 | 343.60 |
| `lmscanary_books-command-blue.1.sqatbrrlhlefwib9snkcjf26d` | 106 | 2.73 | 7.85 | 15.45 | 394.42 | 402.40 |
| `lmscanary_books-command-blue.2.ym9ryusl3apje44e0x017vhvj` | 106 | 2.29 | 7.09 | 12.06 | 392.46 | 396.00 |
| `lmscanary_books-command-green.1.77cso0gilstujmtaacce2mno0` | 106 | 29.33 | 276.00 | 333.26 | 365.65 | 390.60 |
| `lmscanary_books-command-green.2.u8f33jf733dnr588mgepde3ni` | 106 | 30.10 | 272.99 | 320.49 | 362.76 | 388.50 |
| `lmscanary_books-query-blue.1.qg509ix0onjbtpvtutb2uexbe` | 106 | 3.87 | 9.99 | 73.76 | 309.18 | 317.30 |
| `lmscanary_books-query-blue.2.zkblzcubiird1bwt5t4jjr2bt` | 106 | 4.41 | 11.74 | 81.64 | 314.58 | 321.10 |
| `lmscanary_books-query-green.1.vc8v8ts1meuq5yy3z0nxgjvju` | 106 | 29.57 | 263.90 | 409.91 | 278.89 | 298.70 |
| `lmscanary_books-query-green.2.pdumzn2453cg0cm3dvhs848tw` | 106 | 28.85 | 267.75 | 402.38 | 285.53 | 306.20 |
| `lmscanary_mongo.1.nujcra0o3wjcssf6w5c9p086g` | 121 | 11.63 | 53.00 | 68.06 | 90.00 | 200.30 |
| `lmscanary_postgres.1.ddt5b82cayefqe20v5zi12gvi` | 121 | 2.32 | 7.95 | 13.94 | 124.74 | 137.50 |
| `lmscanary_rabbitmq.1.w9etmtdejhfif2wb6kuhkzwpx` | 121 | 28.19 | 249.05 | 305.59 | 146.32 | 208.00 |
| `lmscanary_traefik.1.utdl5vc7kl32l060zg7di91rw` | 121 | 4.20 | 12.18 | 23.24 | 31.97 | 45.41 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 121 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 121 | 0–2 | 0–2 |
| `lmscanary_books-command-green` | 121 | 0–2 | 0–2 |
| `lmscanary_books-query-blue` | 121 | 0–2 | 0–2 |
| `lmscanary_books-query-green` | 121 | 0–2 | 0–2 |
| `lmscanary_mongo` | 121 | 1–1 | 1–1 |
| `lmscanary_postgres` | 121 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 121 | 1–1 | 1–1 |
| `lmscanary_traefik` | 121 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 253 | 253 | 100.00 | 13.51 | 25.61 |
