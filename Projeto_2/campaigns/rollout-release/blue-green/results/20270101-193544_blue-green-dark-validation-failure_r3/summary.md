# Resumo de Execução — `20270101-193729_blue-green-dark-validation-failure_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `blue-green-dark-validation-failure` (rep. `3`) |
| Ambiente / Orquestrador | `blue-green-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T19:37:29Z` |
| Commit / Branch | `e947b3f1ea8e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 989 | 9.92 | 13.88 | 331.20 | 442.16 | 583.94 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=989`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 100 | 100 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T19:38:03.947Z` | `blue_green_started` | candidate=local dark=green live=blue (0.0.1-SNAPSHOT-5a4deb8) |
| `2027-01-01T19:38:30.662Z` | `dark_ready` | slot green (local) healthy with 2/2 replicas |
| `2027-01-01T19:38:37.363Z` | `dark_validation_failed` | post-deploy validation (#46) rejected local on dark slot green |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsbg-k6` | 48 | 2.78 | 4.02 | 4.94 | 18.96 | 20.96 |
| `lmsbg_authnusers-blue.1.1e1l8qd21f9mmzncp7z4sv1xt` | 49 | 29.52 | 43.13 | 49.75 | 275.33 | 278.00 |
| `lmsbg_authnusers-blue.2.qq3r86z0u72ndsmebk5k28n1k` | 49 | 28.72 | 46.39 | 56.17 | 279.16 | 281.80 |
| `lmsbg_authnusers-green.1.w3myxa4qgrl2o1dcbwe8xj99a` | 18 | 57.30 | 103.02 | 103.71 | 201.39 | 266.30 |
| `lmsbg_authnusers-green.2.ybuvyl1yohy6nx4tzbeerrkax` | 18 | 58.21 | 100.78 | 101.55 | 202.68 | 266.90 |
| `lmsbg_postgres.1.hmp9ltek9gxkvrv23uyywrrpm` | 49 | 3.00 | 14.32 | 16.96 | 79.82 | 104.90 |
| `lmsbg_rabbitmq.1.zi4tifh9rjzip6i94dvkob342` | 49 | 24.03 | 175.24 | 252.10 | 136.34 | 193.40 |
| `lmsbg_traefik.1.1q6kso44pas5au21xa8vgce6d` | 49 | 5.10 | 16.70 | 28.51 | 24.58 | 25.58 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsbg_authnusers-blue` | 49 | 2–2 | 2–2 |
| `lmsbg_authnusers-green` | 49 | 0–2 | 0–2 |
| `lmsbg_postgres` | 49 | 1–1 | 1–1 |
| `lmsbg_rabbitmq` | 49 | 1–1 | 1–1 |
| `lmsbg_traefik` | 49 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8192/ping` | 101 | 101 | 100.00 | 13.43 | 31.00 |
