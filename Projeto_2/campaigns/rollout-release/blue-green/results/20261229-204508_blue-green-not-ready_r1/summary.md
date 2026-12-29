# Resumo de Execução — `20261229-204543_blue-green-not-ready_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `blue-green-not-ready` (rep. `1`) |
| Ambiente / Orquestrador | `blue-green-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-29T20:45:43Z` |
| Commit / Branch | `4ee2999e8339` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1560 | 9.95 | 14.94 | 464.89 | 627.85 | 754.58 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1560`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 157 | 157 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-29T20:46:20.218Z` | `blue_green_started` | candidate=v2 dark=green live=blue (v1) |
| `2026-12-29T20:47:52.192Z` | `dark_not_ready` | slot green (v2) did not reach 2 healthy replicas in 90s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsbg-k6` | 73 | 3.30 | 5.37 | 10.77 | 19.55 | 20.87 |
| `lmsbg_authnusers-blue.1.rw6qq658tkfscrhsj64ufamkp` | 75 | 37.92 | 59.97 | 79.29 | 280.00 | 281.70 |
| `lmsbg_authnusers-blue.2.vloebvrcnmy554lc5ukuar5vg` | 75 | 35.71 | 65.90 | 78.98 | 282.07 | 284.30 |
| `lmsbg_authnusers-green.1.f1fval71mqffx4l8u0q8srbwu` | 3 | 96.96 | 98.90 | 99.06 | 75.22 | 102.90 |
| `lmsbg_authnusers-green.1.gyn661y4fl2gr4x781watea69` | 4 | 97.85 | 99.57 | 99.60 | 81.84 | 113.00 |
| `lmsbg_authnusers-green.1.lyh0wpxoqpnrb9qwyvibuxzlr` | 5 | 100.22 | 106.32 | 107.62 | 78.51 | 113.50 |
| `lmsbg_authnusers-green.1.nm5gjeer0v6i9dnlbh2pptlca` | 4 | 99.08 | 102.15 | 102.30 | 73.41 | 104.10 |
| `lmsbg_authnusers-green.1.p9ga78mb6ukongd5v6es40fwi` | 4 | 98.18 | 99.31 | 99.42 | 81.18 | 114.50 |
| `lmsbg_authnusers-green.1.v2wu08otnr6qvmjc80ap6fymo` | 4 | 100.66 | 105.78 | 106.63 | 73.81 | 108.20 |
| `lmsbg_authnusers-green.2.bst8uq2819suqha3qzu075608` | 5 | 101.13 | 108.63 | 110.18 | 76.15 | 111.00 |
| `lmsbg_authnusers-green.2.ldz89nh4572w7mkcqh9b068j6` | 4 | 96.49 | 99.06 | 99.46 | 71.55 | 100.40 |
| `lmsbg_authnusers-green.2.mifvi5zrvthfr3gj0b8siyp4g` | 4 | 101.14 | 104.81 | 105.42 | 71.49 | 104.70 |
| `lmsbg_authnusers-green.2.qflm9fmv1b6s8xee9hjya7jfj` | 4 | 97.59 | 99.20 | 99.23 | 74.83 | 108.00 |
| `lmsbg_authnusers-green.2.scl2j22g9fjjq8gphm9aj3k3p` | 4 | 97.41 | 99.84 | 99.84 | 80.01 | 111.70 |
| `lmsbg_authnusers-green.2.yzca8vn7c2dzv7obh77b54r6y` | 4 | 98.45 | 100.40 | 100.50 | 74.97 | 105.20 |
| `lmsbg_postgres.1.1wxouo300bn2pbrovhhs4mbze` | 75 | 3.51 | 11.74 | 20.80 | 71.76 | 76.48 |
| `lmsbg_rabbitmq.1.urmz8x1pdbhxik8gzfg4zdcyo` | 75 | 27.54 | 189.86 | 269.75 | 140.43 | 192.40 |
| `lmsbg_traefik.1.r5o3cny1z1g4ascka8ubwssz8` | 75 | 5.78 | 17.03 | 31.09 | 26.25 | 29.65 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsbg_authnusers-blue` | 75 | 2–2 | 2–2 |
| `lmsbg_authnusers-green` | 75 | 0–0 | 0–2 |
| `lmsbg_postgres` | 75 | 1–1 | 1–1 |
| `lmsbg_rabbitmq` | 75 | 1–1 | 1–1 |
| `lmsbg_traefik` | 75 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8192/ping` | 159 | 159 | 100.00 | 13.01 | 31.00 |
