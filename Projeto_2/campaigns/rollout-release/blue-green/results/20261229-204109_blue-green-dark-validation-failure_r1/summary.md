# Resumo de Execução — `20261229-204309_blue-green-dark-validation-failure_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `blue-green-dark-validation-failure` (rep. `1`) |
| Ambiente / Orquestrador | `blue-green-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-29T20:43:09Z` |
| Commit / Branch | `4ee2999e8339` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1093 | 9.94 | 15.61 | 375.20 | 589.80 | 806.04 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1093`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 110 | 110 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-29T20:43:45.422Z` | `blue_green_started` | candidate=v2 dark=green live=blue (v1) |
| `2026-12-29T20:44:19.622Z` | `dark_ready` | slot green (v2) healthy with 2/2 replicas |
| `2026-12-29T20:44:28.091Z` | `dark_validation_failed` | post-deploy validation (#46) rejected v2 on dark slot green |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsbg-k6` | 52 | 2.90 | 4.14 | 6.99 | 18.61 | 20.62 |
| `lmsbg_authnusers-blue.1.rw6qq658tkfscrhsj64ufamkp` | 53 | 32.18 | 53.10 | 58.82 | 277.01 | 284.10 |
| `lmsbg_authnusers-blue.2.vloebvrcnmy554lc5ukuar5vg` | 53 | 33.36 | 57.36 | 72.60 | 279.06 | 282.00 |
| `lmsbg_authnusers-green.1.21v0z1xejx3bl82v77vs0ljli` | 22 | 53.29 | 102.12 | 106.99 | 206.65 | 266.80 |
| `lmsbg_authnusers-green.2.fvhdcfwrgvfsabloq2lu5r1vk` | 22 | 53.42 | 101.63 | 102.44 | 205.04 | 264.40 |
| `lmsbg_postgres.1.1wxouo300bn2pbrovhhs4mbze` | 53 | 3.81 | 16.63 | 26.61 | 82.02 | 105.50 |
| `lmsbg_rabbitmq.1.urmz8x1pdbhxik8gzfg4zdcyo` | 53 | 31.76 | 255.58 | 283.32 | 138.05 | 190.40 |
| `lmsbg_traefik.1.r5o3cny1z1g4ascka8ubwssz8` | 53 | 6.35 | 20.64 | 42.72 | 25.38 | 35.78 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsbg_authnusers-blue` | 53 | 2–2 | 2–2 |
| `lmsbg_authnusers-green` | 53 | 0–2 | 0–2 |
| `lmsbg_postgres` | 53 | 1–1 | 1–1 |
| `lmsbg_rabbitmq` | 53 | 1–1 | 1–1 |
| `lmsbg_traefik` | 53 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8192/ping` | 112 | 112 | 100.00 | 12.30 | 31.00 |
