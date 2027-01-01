# Resumo de Execução — `20270101-203610_blue-green-post-switch-rollback_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `blue-green-post-switch-rollback` (rep. `2`) |
| Ambiente / Orquestrador | `blue-green-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T20:36:10Z` |
| Commit / Branch | `61286c7bab74` (`HEAD`, dirty=`True`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1368 | 9.97 | 13.90 | 293.72 | 438.69 | 833.81 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1368`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 138 | 138 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.9 | events.csv |
| TTR | 14.6 | events.csv |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T20:36:45.358Z` | `blue_green_started` | candidate=local dark=green live=blue (0.0.1-SNAPSHOT-5a4deb8) |
| `2027-01-01T20:37:12.699Z` | `dark_ready` | slot green (local) healthy with 2/2 replicas |
| `2027-01-01T20:37:19.711Z` | `dark_validation_passed` | post-deploy validation (#46) passed on dark slot green (local) |
| `2027-01-01T20:37:19.931Z` | `switch_started` | atomic cutover blue (0.0.1-SNAPSHOT-5a4deb8) -> green (local) |
| `2027-01-01T20:37:24.444Z` | `switched_to_candidate` | 100% public traffic routed to green (local) in 5s; blue warm in standby |
| `2027-01-01T20:37:35.571Z` | `fault_injected` | induced post-switch fault (functional-mismatch) on green (local) |
| `2027-01-01T20:37:38.453Z` | `fault_detected` | post-switch validation failed on green (local) |
| `2027-01-01T20:37:43.506Z` | `switchback_completed` | traffic switched atomically back to blue (0.0.1-SNAPSHOT-5a4deb8) in 5 s |
| `2027-01-01T20:37:50.145Z` | `recovered` | 100% on blue (0.0.1-SNAPSHOT-5a4deb8); switch=5s; verified=11s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsbg-k6` | 66 | 2.49 | 3.70 | 4.80 | 19.57 | 21.27 |
| `lmsbg_authnusers-blue.1.rkbiz35szlrfvjjz528550l8v` | 67 | 24.71 | 41.67 | 47.60 | 278.30 | 283.60 |
| `lmsbg_authnusers-blue.2.bcu0g8wvzdhhhesuwvmya1urf` | 67 | 24.80 | 40.52 | 63.18 | 279.91 | 286.50 |
| `lmsbg_authnusers-green.1.e6r6n977b30l9ugcm8j36397v` | 36 | 36.76 | 98.44 | 102.10 | 240.07 | 274.80 |
| `lmsbg_authnusers-green.2.lbp8v6qezb9l6gtp77p8l8ubn` | 36 | 37.62 | 98.45 | 102.26 | 240.27 | 275.70 |
| `lmsbg_postgres.1.j6o3mkdg4nl3x091veb10e140` | 67 | 2.89 | 9.50 | 15.34 | 87.08 | 106.00 |
| `lmsbg_rabbitmq.1.b6oi8aa9guxgku5r8gh6q1qiw` | 67 | 24.33 | 178.26 | 233.86 | 141.65 | 195.60 |
| `lmsbg_traefik.1.qd0lyd1nx3nf0qaju9ckhtfmd` | 67 | 5.45 | 15.07 | 48.21 | 25.34 | 28.86 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsbg_authnusers-blue` | 67 | 2–2 | 2–2 |
| `lmsbg_authnusers-green` | 67 | 0–2 | 0–2 |
| `lmsbg_postgres` | 67 | 1–1 | 1–1 |
| `lmsbg_rabbitmq` | 67 | 1–1 | 1–1 |
| `lmsbg_traefik` | 67 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8192/ping` | 139 | 139 | 100.00 | 12.04 | 31.00 |
