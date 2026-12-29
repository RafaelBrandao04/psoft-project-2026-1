# Resumo de Execução — `20261229-203808_blue-green-success_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `blue-green-success` (rep. `1`) |
| Ambiente / Orquestrador | `blue-green-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-29T20:38:08Z` |
| Commit / Branch | `4ee2999e8339` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1534 | 9.97 | 16.39 | 394.58 | 624.58 | 940.25 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1534`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 154 | 154 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-29T20:38:45.558Z` | `blue_green_started` | candidate=v2 dark=green live=blue (v1) |
| `2026-12-29T20:39:23.267Z` | `dark_ready` | slot green (v2) healthy with 2/2 replicas |
| `2026-12-29T20:39:31.845Z` | `dark_validation_passed` | post-deploy validation (#46) passed on dark slot green (v2) |
| `2026-12-29T20:39:32.112Z` | `switch_started` | atomic cutover blue (v1) -> green (v2) |
| `2026-12-29T20:39:37.075Z` | `switched_to_candidate` | 100% public traffic routed to green (v2) in 5s; blue warm in standby |
| `2026-12-29T20:39:46.567Z` | `post_switch_validated` | public route validated on green (v2) |
| `2026-12-29T20:40:17.213Z` | `promoted` | v2 live on green; previous slot blue (v1) drained and scaled to 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsbg-k6` | 74 | 2.71 | 4.15 | 5.43 | 19.63 | 21.62 |
| `lmsbg_authnusers-blue.1.whhwuvbby9qjiyejclbkpbub4` | 60 | 26.62 | 69.49 | 90.29 | 276.28 | 278.60 |
| `lmsbg_authnusers-blue.2.44esj4n3hy9sb4iwqetwmb6ek` | 60 | 26.56 | 66.42 | 82.11 | 277.84 | 279.60 |
| `lmsbg_authnusers-green.1.vujrfbyxaj3mpfh4vqmk51glh` | 58 | 43.66 | 101.12 | 106.96 | 244.96 | 277.90 |
| `lmsbg_authnusers-green.2.o198cw4mavgr4t7js975fyjeb` | 58 | 44.45 | 102.86 | 105.95 | 242.41 | 275.60 |
| `lmsbg_postgres.1.w9j2jknlsldby8n4yrw2rjcq8` | 75 | 3.35 | 13.40 | 17.29 | 88.32 | 107.20 |
| `lmsbg_rabbitmq.1.skguj6wv5f9czf6rx77uadk4s` | 75 | 29.45 | 197.68 | 253.77 | 138.11 | 193.20 |
| `lmsbg_traefik.1.x6p5v5p7h2xx1dm9gxeg4myej` | 75 | 6.56 | 20.87 | 53.06 | 42.36 | 43.94 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsbg_authnusers-blue` | 75 | 0–2 | 0–2 |
| `lmsbg_authnusers-green` | 75 | 0–2 | 0–2 |
| `lmsbg_postgres` | 75 | 1–1 | 1–1 |
| `lmsbg_rabbitmq` | 75 | 1–1 | 1–1 |
| `lmsbg_traefik` | 75 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8192/ping` | 156 | 156 | 100.00 | 11.92 | 32.00 |
