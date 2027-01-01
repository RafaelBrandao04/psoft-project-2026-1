# Resumo de Execução — `20270101-192925_blue-green-post-switch-rollback_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `blue-green-post-switch-rollback` (rep. `2`) |
| Ambiente / Orquestrador | `blue-green-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T19:29:25Z` |
| Commit / Branch | `e947b3f1ea8e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1359 | 9.94 | 12.08 | 317.96 | 451.48 | 835.30 | 0.000 | 100.000 | 100.00 |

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
| TTD | 2.5 | events.csv |
| TTR | 14.7 | events.csv |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T19:30:00.144Z` | `blue_green_started` | candidate=local dark=green live=blue (0.0.1-SNAPSHOT-5a4deb8) |
| `2027-01-01T19:30:26.764Z` | `dark_ready` | slot green (local) healthy with 2/2 replicas |
| `2027-01-01T19:30:34.049Z` | `dark_validation_passed` | post-deploy validation (#46) passed on dark slot green (local) |
| `2027-01-01T19:30:34.231Z` | `switch_started` | atomic cutover blue (0.0.1-SNAPSHOT-5a4deb8) -> green (local) |
| `2027-01-01T19:30:38.876Z` | `switched_to_candidate` | 100% public traffic routed to green (local) in 4s; blue warm in standby |
| `2027-01-01T19:30:49.742Z` | `fault_injected` | induced post-switch fault (functional-mismatch) on green (local) |
| `2027-01-01T19:30:52.221Z` | `fault_detected` | post-switch validation failed on green (local) |
| `2027-01-01T19:30:56.715Z` | `switchback_completed` | traffic switched atomically back to blue (0.0.1-SNAPSHOT-5a4deb8) in 4 s |
| `2027-01-01T19:31:04.467Z` | `recovered` | 100% on blue (0.0.1-SNAPSHOT-5a4deb8); switch=4s; verified=12s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsbg-k6` | 66 | 2.66 | 3.89 | 4.69 | 19.04 | 20.49 |
| `lmsbg_authnusers-blue.1.yp1ucng2glynfyyatp7kybywf` | 67 | 24.16 | 44.82 | 51.94 | 281.53 | 283.00 |
| `lmsbg_authnusers-blue.2.8tq37z4acd2cr35jtvssgzyi0` | 67 | 22.33 | 37.60 | 59.28 | 282.39 | 283.40 |
| `lmsbg_authnusers-green.1.jwm8o2he7spgrie58qv0iu2pa` | 36 | 39.11 | 100.26 | 100.98 | 238.04 | 274.70 |
| `lmsbg_authnusers-green.2.r4p0hir2m2djmvioaacbtfoa5` | 36 | 41.77 | 99.71 | 100.67 | 238.37 | 274.60 |
| `lmsbg_postgres.1.u04j95zt81dzp7zec14sgih10` | 67 | 2.75 | 9.36 | 21.25 | 87.75 | 106.60 |
| `lmsbg_rabbitmq.1.2wewbybmkly5so1pzsfyyw4vq` | 67 | 24.54 | 186.29 | 266.70 | 138.30 | 192.20 |
| `lmsbg_traefik.1.p82t8g8cjk8xbn61gfyvjvecr` | 67 | 5.07 | 17.91 | 28.12 | 27.11 | 32.81 |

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
| `gateway` | `http://localhost:8192/ping` | 138 | 138 | 100.00 | 13.82 | 32.00 |
