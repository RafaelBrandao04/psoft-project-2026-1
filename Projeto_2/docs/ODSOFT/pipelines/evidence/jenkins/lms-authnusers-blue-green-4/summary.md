# Resumo de Execução — `20270102-151621_blue-green-post-switch-rollback_r4`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `blue-green-post-switch-rollback` (rep. `4`) |
| Ambiente / Orquestrador | `blue-green-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-02T15:16:21Z` |
| Commit / Branch | `11fbb34bf308` (`HEAD`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1383 | 9.98 | 12.98 | 275.45 | 429.14 | 783.76 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1383`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 139 | 139 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 3.1 | events.csv |
| TTR | 16.2 | events.csv |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-02T15:16:55.822Z` | `blue_green_started` | candidate=0.0.1-SNAPSHOT-9a8b65c@6acf16314bb9 dark=green live=blue (0.0.1-SNAPSHOT-5a4deb8@f10b7da6255f) |
| `2027-01-02T15:17:22.293Z` | `dark_ready` | slot green (0.0.1-SNAPSHOT-9a8b65c@6acf16314bb9) healthy with 2/2 replicas |
| `2027-01-02T15:17:29.701Z` | `dark_validation_passed` | post-deploy validation (#46) passed on dark slot green (0.0.1-SNAPSHOT-9a8b65c@6acf16314bb9) |
| `2027-01-02T15:17:30.011Z` | `switch_started` | atomic cutover blue (0.0.1-SNAPSHOT-5a4deb8@f10b7da6255f) -> green (0.0.1-SNAPSHOT-9a8b65c@6acf16314bb9) |
| `2027-01-02T15:17:34.816Z` | `switched_to_candidate` | 100% public traffic routed to green (0.0.1-SNAPSHOT-9a8b65c@6acf16314bb9) in 5s; blue warm in standby |
| `2027-01-02T15:17:46.144Z` | `fault_injected` | induced post-switch fault (functional-mismatch) on green (0.0.1-SNAPSHOT-9a8b65c@6acf16314bb9) |
| `2027-01-02T15:17:49.289Z` | `fault_detected` | post-switch validation failed on green (0.0.1-SNAPSHOT-9a8b65c@6acf16314bb9) |
| `2027-01-02T15:17:54.236Z` | `switchback_completed` | traffic switched atomically back to blue (0.0.1-SNAPSHOT-5a4deb8@f10b7da6255f) in 5 s |
| `2027-01-02T15:18:02.299Z` | `recovered` | 100% on blue (0.0.1-SNAPSHOT-5a4deb8@f10b7da6255f); switch=5s; verified=13s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsbg-k6` | 67 | 2.43 | 3.57 | 4.08 | 19.07 | 20.82 |
| `lmsbg_authnusers-blue.1.x7qz3nmts96qpfino5juh42sh` | 68 | 23.33 | 44.23 | 56.15 | 278.19 | 285.00 |
| `lmsbg_authnusers-blue.2.tanazpdxe2ads005a3b793fyf` | 68 | 23.11 | 39.63 | 69.14 | 278.22 | 284.60 |
| `lmsbg_authnusers-green.1.ofa6wkuj2aw2ul6ttr0sjw91e` | 38 | 35.63 | 100.37 | 103.39 | 245.70 | 275.40 |
| `lmsbg_authnusers-green.2.zpasltpdkup50wuibvt6dvyqc` | 38 | 37.31 | 99.23 | 103.33 | 246.04 | 276.90 |
| `lmsbg_postgres.1.omr0h959qziyq2uh8qwxggg7y` | 68 | 2.72 | 10.73 | 13.62 | 88.67 | 106.50 |
| `lmsbg_rabbitmq.1.mz2oas3c1d0rz3bp07vvhvv78` | 68 | 23.98 | 195.62 | 274.86 | 134.51 | 188.50 |
| `lmsbg_traefik.1.uix5encbcu2sx48n3w7z89j3t` | 68 | 5.01 | 14.44 | 29.73 | 39.45 | 41.41 |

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
| `gateway` | `http://localhost:8192/ping` | 140 | 140 | 100.00 | 11.41 | 32.00 |
