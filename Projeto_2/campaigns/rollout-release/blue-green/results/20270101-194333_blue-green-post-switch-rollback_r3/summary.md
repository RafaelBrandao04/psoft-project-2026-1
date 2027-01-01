# Resumo de Execução — `20270101-194407_blue-green-post-switch-rollback_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `blue-green-post-switch-rollback` (rep. `3`) |
| Ambiente / Orquestrador | `blue-green-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T19:44:07Z` |
| Commit / Branch | `e947b3f1ea8e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1363 | 9.94 | 12.06 | 309.80 | 507.07 | 655.91 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1363`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 138 | 138 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.8 | events.csv |
| TTR | 15.4 | events.csv |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T19:44:42.333Z` | `blue_green_started` | candidate=local dark=green live=blue (0.0.1-SNAPSHOT-5a4deb8) |
| `2027-01-01T19:45:08.834Z` | `dark_ready` | slot green (local) healthy with 2/2 replicas |
| `2027-01-01T19:45:16.046Z` | `dark_validation_passed` | post-deploy validation (#46) passed on dark slot green (local) |
| `2027-01-01T19:45:16.211Z` | `switch_started` | atomic cutover blue (0.0.1-SNAPSHOT-5a4deb8) -> green (local) |
| `2027-01-01T19:45:20.432Z` | `switched_to_candidate` | 100% public traffic routed to green (local) in 4s; blue warm in standby |
| `2027-01-01T19:45:31.745Z` | `fault_injected` | induced post-switch fault (functional-mismatch) on green (local) |
| `2027-01-01T19:45:34.567Z` | `fault_detected` | post-switch validation failed on green (local) |
| `2027-01-01T19:45:39.117Z` | `switchback_completed` | traffic switched atomically back to blue (0.0.1-SNAPSHOT-5a4deb8) in 4 s |
| `2027-01-01T19:45:47.161Z` | `recovered` | 100% on blue (0.0.1-SNAPSHOT-5a4deb8); switch=4s; verified=13s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsbg-k6` | 66 | 2.59 | 4.18 | 8.31 | 19.25 | 20.71 |
| `lmsbg_authnusers-blue.1.1e1l8qd21f9mmzncp7z4sv1xt` | 68 | 24.15 | 39.36 | 88.79 | 279.11 | 281.10 |
| `lmsbg_authnusers-blue.2.qq3r86z0u72ndsmebk5k28n1k` | 68 | 23.71 | 40.71 | 68.58 | 282.60 | 283.50 |
| `lmsbg_authnusers-green.1.qudwwn7xmigng4kfd03pcvj16` | 37 | 39.45 | 100.67 | 103.56 | 238.95 | 274.40 |
| `lmsbg_authnusers-green.2.1ynph4ueyzv4jzmhdr2h6l6mc` | 36 | 39.18 | 99.33 | 103.84 | 238.18 | 274.70 |
| `lmsbg_postgres.1.hmp9ltek9gxkvrv23uyywrrpm` | 68 | 2.84 | 9.65 | 25.01 | 88.16 | 107.80 |
| `lmsbg_rabbitmq.1.zi4tifh9rjzip6i94dvkob342` | 68 | 30.55 | 193.49 | 213.91 | 137.97 | 194.20 |
| `lmsbg_traefik.1.1q6kso44pas5au21xa8vgce6d` | 68 | 6.77 | 16.64 | 63.78 | 27.26 | 33.23 |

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
| `gateway` | `http://localhost:8192/ping` | 139 | 139 | 100.00 | 15.77 | 31.00 |
