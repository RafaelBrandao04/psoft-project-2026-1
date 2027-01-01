# Resumo de Execução — `20270101-191056_blue-green-not-ready_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `blue-green-not-ready` (rep. `1`) |
| Ambiente / Orquestrador | `blue-green-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T19:10:56Z` |
| Commit / Branch | `e947b3f1ea8e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1554 | 9.94 | 17.23 | 496.00 | 746.76 | 1345.53 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1554`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 156 | 156 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T19:11:32.464Z` | `blue_green_started` | candidate=local dark=green live=blue (0.0.1-SNAPSHOT-5a4deb8) |
| `2027-01-01T19:13:03.643Z` | `dark_not_ready` | slot green (local) did not reach 2 healthy replicas in 90s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsbg-k6` | 71 | 3.55 | 6.03 | 7.72 | 19.36 | 21.46 |
| `lmsbg_authnusers-blue.1.hftxctm1u24vyqsz3kh0zkevf` | 72 | 42.30 | 77.94 | 109.74 | 278.10 | 278.90 |
| `lmsbg_authnusers-blue.2.1rr5gk66i1mvdslk9vtnnnzay` | 72 | 41.21 | 76.75 | 106.40 | 280.51 | 281.50 |
| `lmsbg_authnusers-green.1.294i485y0bhwth70w4ylz9uqo` | 5 | 101.44 | 105.25 | 105.86 | 71.20 | 106.80 |
| `lmsbg_authnusers-green.1.ahat2j3dp3jd79g6tel3krj67` | 4 | 102.33 | 105.25 | 105.70 | 72.27 | 103.90 |
| `lmsbg_authnusers-green.1.kipk8ebz7udncd0skndher5s8` | 5 | 100.47 | 106.66 | 108.17 | 59.79 | 104.50 |
| `lmsbg_authnusers-green.1.nvwqmttr43tue57x34xnlzyfo` | 6 | 100.84 | 107.97 | 110.29 | 81.78 | 112.90 |
| `lmsbg_authnusers-green.1.ph5ywuccy409mliirhjscjclg` | 4 | 102.63 | 108.06 | 108.71 | 71.66 | 103.70 |
| `lmsbg_authnusers-green.1.rokppg4qkb31fuzo7tonz468e` | 4 | 98.99 | 101.29 | 101.35 | 81.58 | 112.00 |
| `lmsbg_authnusers-green.2.0vi4zm4ssk6ys07mxreaz9blr` | 5 | 100.56 | 106.81 | 108.64 | 73.32 | 109.20 |
| `lmsbg_authnusers-green.2.23chrcw0kx33fhh8320awgzxt` | 5 | 101.41 | 104.49 | 104.69 | 79.52 | 113.80 |
| `lmsbg_authnusers-green.2.k2fifbaue7yqy91dxya1deovd` | 4 | 100.81 | 106.48 | 107.51 | 73.65 | 104.90 |
| `lmsbg_authnusers-green.2.lp3y21bodjn4h3omtceeveg5m` | 6 | 103.16 | 110.82 | 112.49 | 78.65 | 109.60 |
| `lmsbg_authnusers-green.2.nuojulhdx7lvj1q498u8gf3vs` | 4 | 102.70 | 106.93 | 107.16 | 72.47 | 103.00 |
| `lmsbg_authnusers-green.2.pr5ruvmua4215p759gb8q5fgj` | 4 | 99.52 | 103.18 | 103.62 | 80.31 | 110.90 |
| `lmsbg_postgres.1.ykij7nucqtvh78a3wyf5qu8q4` | 72 | 3.31 | 13.27 | 23.87 | 74.51 | 75.19 |
| `lmsbg_rabbitmq.1.bt5ysckqbjik6wtb3encp72fc` | 72 | 35.27 | 227.60 | 292.29 | 147.64 | 199.40 |
| `lmsbg_traefik.1.szemtfnlp7h3bkki9xhx7o98v` | 72 | 5.37 | 16.11 | 30.18 | 25.72 | 26.48 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsbg_authnusers-blue` | 72 | 2–2 | 2–2 |
| `lmsbg_authnusers-green` | 72 | 0–0 | 0–2 |
| `lmsbg_postgres` | 72 | 1–1 | 1–1 |
| `lmsbg_rabbitmq` | 72 | 1–1 | 1–1 |
| `lmsbg_traefik` | 72 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8192/ping` | 158 | 158 | 100.00 | 17.20 | 47.00 |
