# Resumo de Execução — `20270101-193253_blue-green-success_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `blue-green-success` (rep. `3`) |
| Ambiente / Orquestrador | `blue-green-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T19:32:53Z` |
| Commit / Branch | `e947b3f1ea8e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1340 | 9.95 | 13.06 | 303.40 | 412.30 | 562.53 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1340`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 135 | 135 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T19:33:28.150Z` | `blue_green_started` | candidate=local dark=green live=blue (0.0.1-SNAPSHOT-5a4deb8) |
| `2027-01-01T19:33:54.726Z` | `dark_ready` | slot green (local) healthy with 2/2 replicas |
| `2027-01-01T19:33:59.248Z` | `dark_validation_passed` | post-deploy validation (#46) passed on dark slot green (local) |
| `2027-01-01T19:33:59.461Z` | `switch_started` | atomic cutover blue (0.0.1-SNAPSHOT-5a4deb8) -> green (local) |
| `2027-01-01T19:34:03.760Z` | `switched_to_candidate` | 100% public traffic routed to green (local) in 4s; blue warm in standby |
| `2027-01-01T19:34:11.613Z` | `post_switch_validated` | public route validated on green (local) |
| `2027-01-01T19:34:41.235Z` | `promoted` | local live on green; previous slot blue (0.0.1-SNAPSHOT-5a4deb8) drained and scaled to 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsbg-k6` | 65 | 2.59 | 3.53 | 4.63 | 19.24 | 20.32 |
| `lmsbg_authnusers-blue.1.yp1ucng2glynfyyatp7kybywf` | 51 | 17.19 | 35.88 | 51.26 | 281.75 | 282.70 |
| `lmsbg_authnusers-blue.2.8tq37z4acd2cr35jtvssgzyi0` | 51 | 16.71 | 38.86 | 43.52 | 282.81 | 283.80 |
| `lmsbg_authnusers-green.1.k2vomg9ykekmyyl4fbv247kfp` | 50 | 40.70 | 100.80 | 105.52 | 249.24 | 278.10 |
| `lmsbg_authnusers-green.2.kb64723py5lu16q2pvmstvwya` | 50 | 41.30 | 100.55 | 105.18 | 249.63 | 278.40 |
| `lmsbg_postgres.1.u04j95zt81dzp7zec14sgih10` | 66 | 2.66 | 9.88 | 14.76 | 87.08 | 106.50 |
| `lmsbg_rabbitmq.1.2wewbybmkly5so1pzsfyyw4vq` | 66 | 23.48 | 180.85 | 239.62 | 139.61 | 195.40 |
| `lmsbg_traefik.1.p82t8g8cjk8xbn61gfyvjvecr` | 66 | 5.03 | 13.47 | 26.97 | 28.42 | 29.60 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsbg_authnusers-blue` | 66 | 0–2 | 0–2 |
| `lmsbg_authnusers-green` | 66 | 0–2 | 0–2 |
| `lmsbg_postgres` | 66 | 1–1 | 1–1 |
| `lmsbg_rabbitmq` | 66 | 1–1 | 1–1 |
| `lmsbg_traefik` | 66 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8192/ping` | 136 | 136 | 100.00 | 15.16 | 31.00 |
