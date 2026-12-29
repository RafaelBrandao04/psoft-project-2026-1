# Resumo de Execução — `20261229-204906_blue-green-post-switch-rollback_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `blue-green-post-switch-rollback` (rep. `1`) |
| Ambiente / Orquestrador | `blue-green-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-29T20:49:06Z` |
| Commit / Branch | `4ee2999e8339` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1374 | 9.96 | 11.25 | 269.96 | 407.37 | 516.88 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1374`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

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
| TTR | 15.6 | events.csv |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-29T20:49:41.398Z` | `blue_green_started` | candidate=v2 dark=green live=blue (v1) |
| `2026-12-29T20:50:08.037Z` | `dark_ready` | slot green (v2) healthy with 2/2 replicas |
| `2026-12-29T20:50:15.103Z` | `dark_validation_passed` | post-deploy validation (#46) passed on dark slot green (v2) |
| `2026-12-29T20:50:15.364Z` | `switch_started` | atomic cutover blue (v1) -> green (v2) |
| `2026-12-29T20:50:20.018Z` | `switched_to_candidate` | 100% public traffic routed to green (v2) in 4s; blue warm in standby |
| `2026-12-29T20:50:31.286Z` | `fault_injected` | induced post-switch fault (functional-mismatch) on green (v2) |
| `2026-12-29T20:50:34.206Z` | `fault_detected` | post-switch validation failed on green (v2) |
| `2026-12-29T20:50:38.788Z` | `switchback_completed` | traffic switched atomically back to blue (v1) in 4 s |
| `2026-12-29T20:50:46.854Z` | `recovered` | 100% on blue (v1); switch=4s; verified=12s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsbg-k6` | 67 | 2.61 | 3.87 | 5.63 | 19.16 | 21.16 |
| `lmsbg_authnusers-blue.1.rw6qq658tkfscrhsj64ufamkp` | 69 | 20.95 | 41.77 | 52.82 | 280.91 | 281.80 |
| `lmsbg_authnusers-blue.2.vloebvrcnmy554lc5ukuar5vg` | 69 | 21.21 | 35.23 | 48.82 | 282.90 | 283.70 |
| `lmsbg_authnusers-green.1.zmgx0xsxjimmym0zpx5edv9mf` | 36 | 34.99 | 98.59 | 101.23 | 239.68 | 273.10 |
| `lmsbg_authnusers-green.2.lzh9vx4hpqjgf68en41bqvql5` | 36 | 35.82 | 99.01 | 104.39 | 239.87 | 274.00 |
| `lmsbg_postgres.1.1wxouo300bn2pbrovhhs4mbze` | 69 | 2.73 | 9.35 | 16.88 | 87.55 | 107.10 |
| `lmsbg_rabbitmq.1.urmz8x1pdbhxik8gzfg4zdcyo` | 69 | 24.77 | 193.10 | 230.70 | 139.77 | 196.90 |
| `lmsbg_traefik.1.r5o3cny1z1g4ascka8ubwssz8` | 69 | 5.15 | 16.81 | 22.96 | 26.29 | 30.89 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsbg_authnusers-blue` | 69 | 2–2 | 2–2 |
| `lmsbg_authnusers-green` | 69 | 0–2 | 0–2 |
| `lmsbg_postgres` | 69 | 1–1 | 1–1 |
| `lmsbg_rabbitmq` | 69 | 1–1 | 1–1 |
| `lmsbg_traefik` | 69 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8192/ping` | 140 | 140 | 100.00 | 14.09 | 31.00 |
