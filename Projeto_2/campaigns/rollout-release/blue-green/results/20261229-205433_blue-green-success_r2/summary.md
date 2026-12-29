# Resumo de Execução — `20261229-205508_blue-green-success_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `blue-green-success` (rep. `2`) |
| Ambiente / Orquestrador | `blue-green-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-29T20:55:08Z` |
| Commit / Branch | `4ee2999e8339` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1375 | 9.97 | 12.36 | 253.50 | 371.78 | 557.93 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1375`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 139 | 139 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-29T20:55:43.310Z` | `blue_green_started` | candidate=v2 dark=green live=blue (v1) |
| `2026-12-29T20:56:10.267Z` | `dark_ready` | slot green (v2) healthy with 2/2 replicas |
| `2026-12-29T20:56:17.129Z` | `dark_validation_passed` | post-deploy validation (#46) passed on dark slot green (v2) |
| `2026-12-29T20:56:17.334Z` | `switch_started` | atomic cutover blue (v1) -> green (v2) |
| `2026-12-29T20:56:21.908Z` | `switched_to_candidate` | 100% public traffic routed to green (v2) in 4s; blue warm in standby |
| `2026-12-29T20:56:30.009Z` | `post_switch_validated` | public route validated on green (v2) |
| `2026-12-29T20:56:59.727Z` | `promoted` | v2 live on green; previous slot blue (v1) drained and scaled to 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsbg-k6` | 67 | 2.28 | 3.52 | 4.72 | 19.39 | 20.85 |
| `lmsbg_authnusers-blue.1.rw6qq658tkfscrhsj64ufamkp` | 53 | 16.01 | 34.74 | 40.12 | 281.82 | 282.50 |
| `lmsbg_authnusers-blue.2.vloebvrcnmy554lc5ukuar5vg` | 53 | 16.60 | 34.45 | 51.06 | 283.81 | 285.70 |
| `lmsbg_authnusers-green.1.ev1aznt5xt3l0itthx7jpvo2f` | 52 | 35.03 | 99.49 | 102.76 | 253.60 | 278.00 |
| `lmsbg_authnusers-green.2.q4zbb22ibyvw8h4rh4u4mvhnu` | 52 | 35.11 | 98.53 | 101.50 | 253.88 | 278.10 |
| `lmsbg_postgres.1.1wxouo300bn2pbrovhhs4mbze` | 69 | 2.93 | 10.55 | 18.36 | 87.62 | 106.90 |
| `lmsbg_rabbitmq.1.urmz8x1pdbhxik8gzfg4zdcyo` | 69 | 23.89 | 185.03 | 207.19 | 138.47 | 193.50 |
| `lmsbg_traefik.1.r5o3cny1z1g4ascka8ubwssz8` | 69 | 5.30 | 17.27 | 33.42 | 29.45 | 41.35 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsbg_authnusers-blue` | 69 | 0–2 | 0–2 |
| `lmsbg_authnusers-green` | 69 | 0–2 | 0–2 |
| `lmsbg_postgres` | 69 | 1–1 | 1–1 |
| `lmsbg_rabbitmq` | 69 | 1–1 | 1–1 |
| `lmsbg_traefik` | 69 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8192/ping` | 140 | 140 | 100.00 | 13.89 | 31.00 |
