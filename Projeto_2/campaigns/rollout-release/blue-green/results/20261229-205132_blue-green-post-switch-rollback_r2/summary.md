# Resumo de Execução — `20261229-205207_blue-green-post-switch-rollback_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `blue-green-post-switch-rollback` (rep. `2`) |
| Ambiente / Orquestrador | `blue-green-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-29T20:52:07Z` |
| Commit / Branch | `4ee2999e8339` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1384 | 9.97 | 11.72 | 275.64 | 387.90 | 609.52 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1384`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 139 | 139 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.7 | events.csv |
| TTR | 16.1 | events.csv |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-29T20:52:42.754Z` | `blue_green_started` | candidate=v2 dark=green live=blue (v1) |
| `2026-12-29T20:53:09.755Z` | `dark_ready` | slot green (v2) healthy with 2/2 replicas |
| `2026-12-29T20:53:16.939Z` | `dark_validation_passed` | post-deploy validation (#46) passed on dark slot green (v2) |
| `2026-12-29T20:53:17.160Z` | `switch_started` | atomic cutover blue (v1) -> green (v2) |
| `2026-12-29T20:53:21.803Z` | `switched_to_candidate` | 100% public traffic routed to green (v2) in 4s; blue warm in standby |
| `2026-12-29T20:53:32.910Z` | `fault_injected` | induced post-switch fault (functional-mismatch) on green (v2) |
| `2026-12-29T20:53:35.635Z` | `fault_detected` | post-switch validation failed on green (v2) |
| `2026-12-29T20:53:40.383Z` | `switchback_completed` | traffic switched atomically back to blue (v1) in 5 s |
| `2026-12-29T20:53:49.008Z` | `recovered` | 100% on blue (v1); switch=5s; verified=13s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsbg-k6` | 67 | 2.45 | 3.93 | 4.36 | 19.29 | 20.91 |
| `lmsbg_authnusers-blue.1.rw6qq658tkfscrhsj64ufamkp` | 68 | 20.99 | 36.60 | 41.86 | 281.55 | 282.60 |
| `lmsbg_authnusers-blue.2.vloebvrcnmy554lc5ukuar5vg` | 68 | 22.18 | 40.12 | 48.88 | 283.59 | 287.20 |
| `lmsbg_authnusers-green.1.vkzfkkr9ixppr75upe4rqwn86` | 37 | 36.43 | 99.89 | 101.11 | 241.37 | 276.20 |
| `lmsbg_authnusers-green.2.i9eguuos5o1sg7cs1seu0q08d` | 37 | 36.78 | 100.12 | 105.08 | 239.99 | 274.40 |
| `lmsbg_postgres.1.1wxouo300bn2pbrovhhs4mbze` | 68 | 2.72 | 9.03 | 15.99 | 88.12 | 106.20 |
| `lmsbg_rabbitmq.1.urmz8x1pdbhxik8gzfg4zdcyo` | 68 | 22.39 | 177.12 | 283.90 | 137.86 | 192.00 |
| `lmsbg_traefik.1.r5o3cny1z1g4ascka8ubwssz8` | 68 | 5.05 | 14.47 | 36.28 | 29.57 | 39.45 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsbg_authnusers-blue` | 68 | 2–2 | 2–2 |
| `lmsbg_authnusers-green` | 68 | 0–2 | 0–2 |
| `lmsbg_postgres` | 68 | 1–1 | 1–1 |
| `lmsbg_rabbitmq` | 68 | 1–1 | 1–1 |
| `lmsbg_traefik` | 68 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8192/ping` | 141 | 141 | 100.00 | 14.95 | 32.00 |
