# Resumo de Execução — `20270101-191445_blue-green-post-switch-rollback_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `blue-green-post-switch-rollback` (rep. `1`) |
| Ambiente / Orquestrador | `blue-green-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T19:14:45Z` |
| Commit / Branch | `e947b3f1ea8e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1359 | 9.93 | 12.15 | 294.38 | 441.02 | 885.17 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1359`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 137 | 137 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.7 | events.csv |
| TTR | 14.7 | events.csv |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T19:15:20.212Z` | `blue_green_started` | candidate=local dark=green live=blue (0.0.1-SNAPSHOT-5a4deb8) |
| `2027-01-01T19:15:46.912Z` | `dark_ready` | slot green (local) healthy with 2/2 replicas |
| `2027-01-01T19:15:54.207Z` | `dark_validation_passed` | post-deploy validation (#46) passed on dark slot green (local) |
| `2027-01-01T19:15:54.378Z` | `switch_started` | atomic cutover blue (0.0.1-SNAPSHOT-5a4deb8) -> green (local) |
| `2027-01-01T19:15:58.737Z` | `switched_to_candidate` | 100% public traffic routed to green (local) in 4s; blue warm in standby |
| `2027-01-01T19:16:09.710Z` | `fault_injected` | induced post-switch fault (functional-mismatch) on green (local) |
| `2027-01-01T19:16:12.457Z` | `fault_detected` | post-switch validation failed on green (local) |
| `2027-01-01T19:16:16.871Z` | `switchback_completed` | traffic switched atomically back to blue (0.0.1-SNAPSHOT-5a4deb8) in 4 s |
| `2027-01-01T19:16:24.396Z` | `recovered` | 100% on blue (0.0.1-SNAPSHOT-5a4deb8); switch=4s; verified=12s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsbg-k6` | 66 | 2.62 | 3.89 | 5.61 | 19.54 | 20.89 |
| `lmsbg_authnusers-blue.1.hftxctm1u24vyqsz3kh0zkevf` | 67 | 23.08 | 40.23 | 50.61 | 279.08 | 280.60 |
| `lmsbg_authnusers-blue.2.1rr5gk66i1mvdslk9vtnnnzay` | 67 | 23.65 | 50.02 | 67.64 | 281.48 | 282.90 |
| `lmsbg_authnusers-green.1.rdrddlyjfhnsfmc04k415x2hh` | 36 | 39.88 | 99.57 | 102.05 | 238.19 | 275.20 |
| `lmsbg_authnusers-green.2.y3x2p6xwu5awxzpsqh8vlq08b` | 36 | 41.52 | 101.66 | 108.08 | 237.33 | 274.90 |
| `lmsbg_postgres.1.ykij7nucqtvh78a3wyf5qu8q4` | 67 | 2.86 | 10.74 | 12.63 | 90.35 | 109.30 |
| `lmsbg_rabbitmq.1.bt5ysckqbjik6wtb3encp72fc` | 67 | 24.63 | 201.13 | 271.68 | 143.83 | 200.30 |
| `lmsbg_traefik.1.szemtfnlp7h3bkki9xhx7o98v` | 67 | 5.95 | 14.68 | 69.55 | 27.34 | 39.37 |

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
| `gateway` | `http://localhost:8192/ping` | 138 | 138 | 100.00 | 14.00 | 32.00 |
