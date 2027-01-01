# Resumo de Execução — `20270101-190754_blue-green-dark-validation-failure_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `blue-green-dark-validation-failure` (rep. `1`) |
| Ambiente / Orquestrador | `blue-green-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T19:07:54Z` |
| Commit / Branch | `e947b3f1ea8e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1048 | 9.91 | 13.59 | 301.80 | 513.16 | 1508.43 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1048`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 106 | 106 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T19:08:29.089Z` | `blue_green_started` | candidate=local dark=green live=blue (0.0.1-SNAPSHOT-5a4deb8) |
| `2027-01-01T19:09:01.055Z` | `dark_ready` | slot green (local) healthy with 2/2 replicas |
| `2027-01-01T19:09:08.600Z` | `dark_validation_failed` | post-deploy validation (#46) rejected local on dark slot green |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsbg-k6` | 51 | 2.59 | 3.63 | 4.74 | 20.66 | 22.90 |
| `lmsbg_authnusers-blue.1.hftxctm1u24vyqsz3kh0zkevf` | 52 | 30.13 | 50.74 | 65.81 | 275.76 | 283.90 |
| `lmsbg_authnusers-blue.2.1rr5gk66i1mvdslk9vtnnnzay` | 52 | 30.29 | 51.58 | 114.38 | 277.91 | 284.20 |
| `lmsbg_authnusers-green.1.vnc4su0fbye2br6x96oosqgty` | 21 | 50.77 | 100.20 | 103.52 | 210.41 | 266.20 |
| `lmsbg_authnusers-green.2.uqfywz7oqe1rm04vfd9z998gx` | 21 | 51.43 | 103.13 | 104.20 | 209.70 | 268.40 |
| `lmsbg_postgres.1.ykij7nucqtvh78a3wyf5qu8q4` | 52 | 3.44 | 18.95 | 28.34 | 84.17 | 107.80 |
| `lmsbg_rabbitmq.1.bt5ysckqbjik6wtb3encp72fc` | 52 | 28.76 | 192.35 | 241.14 | 144.31 | 199.30 |
| `lmsbg_traefik.1.szemtfnlp7h3bkki9xhx7o98v` | 52 | 6.27 | 25.48 | 41.80 | 24.99 | 26.37 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsbg_authnusers-blue` | 52 | 2–2 | 2–2 |
| `lmsbg_authnusers-green` | 52 | 0–2 | 0–2 |
| `lmsbg_postgres` | 52 | 1–1 | 1–1 |
| `lmsbg_rabbitmq` | 52 | 1–1 | 1–1 |
| `lmsbg_traefik` | 52 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8192/ping` | 107 | 107 | 100.00 | 15.61 | 31.70 |
