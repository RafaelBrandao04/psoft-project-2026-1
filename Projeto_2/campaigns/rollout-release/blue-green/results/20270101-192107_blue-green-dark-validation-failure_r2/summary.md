# Resumo de Execução — `20270101-192245_blue-green-dark-validation-failure_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `blue-green-dark-validation-failure` (rep. `2`) |
| Ambiente / Orquestrador | `blue-green-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T19:22:45Z` |
| Commit / Branch | `e947b3f1ea8e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 995 | 9.92 | 12.98 | 318.79 | 495.99 | 634.15 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=995`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 101 | 101 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T19:23:20.281Z` | `blue_green_started` | candidate=local dark=green live=blue (0.0.1-SNAPSHOT-5a4deb8) |
| `2027-01-01T19:23:46.981Z` | `dark_ready` | slot green (local) healthy with 2/2 replicas |
| `2027-01-01T19:23:54.220Z` | `dark_validation_failed` | post-deploy validation (#46) rejected local on dark slot green |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsbg-k6` | 48 | 2.81 | 4.12 | 6.07 | 18.72 | 20.41 |
| `lmsbg_authnusers-blue.1.yp1ucng2glynfyyatp7kybywf` | 50 | 29.80 | 49.74 | 57.57 | 277.72 | 284.40 |
| `lmsbg_authnusers-blue.2.8tq37z4acd2cr35jtvssgzyi0` | 50 | 30.26 | 50.14 | 64.85 | 278.84 | 281.10 |
| `lmsbg_authnusers-green.1.pkwqz2ju4tftcyvodeop5sxqy` | 19 | 58.82 | 104.01 | 105.65 | 204.35 | 267.40 |
| `lmsbg_authnusers-green.2.ydjnsna4h97sh0gujymljamy8` | 18 | 54.60 | 103.30 | 103.84 | 201.70 | 265.80 |
| `lmsbg_postgres.1.u04j95zt81dzp7zec14sgih10` | 50 | 3.14 | 10.94 | 24.76 | 80.37 | 105.30 |
| `lmsbg_rabbitmq.1.2wewbybmkly5so1pzsfyyw4vq` | 50 | 22.62 | 173.27 | 233.42 | 136.92 | 191.00 |
| `lmsbg_traefik.1.p82t8g8cjk8xbn61gfyvjvecr` | 50 | 7.75 | 41.64 | 64.63 | 25.27 | 26.38 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsbg_authnusers-blue` | 50 | 2–2 | 2–2 |
| `lmsbg_authnusers-green` | 50 | 0–2 | 0–2 |
| `lmsbg_postgres` | 50 | 1–1 | 1–1 |
| `lmsbg_rabbitmq` | 50 | 1–1 | 1–1 |
| `lmsbg_traefik` | 50 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8192/ping` | 102 | 102 | 100.00 | 13.65 | 31.95 |
