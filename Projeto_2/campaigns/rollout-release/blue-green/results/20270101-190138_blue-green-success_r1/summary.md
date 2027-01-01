# Resumo de Execução — `20270101-190316_blue-green-success_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `blue-green-success` (rep. `1`) |
| Ambiente / Orquestrador | `blue-green-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T19:03:16Z` |
| Commit / Branch | `e947b3f1ea8e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1373 | 9.96 | 14.67 | 320.99 | 451.51 | 1122.10 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1373`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 139 | 139 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T19:03:51.177Z` | `blue_green_started` | candidate=local dark=green live=blue (0.0.1-SNAPSHOT-5a4deb8) |
| `2027-01-01T19:04:18.283Z` | `dark_ready` | slot green (local) healthy with 2/2 replicas |
| `2027-01-01T19:04:25.517Z` | `dark_validation_passed` | post-deploy validation (#46) passed on dark slot green (local) |
| `2027-01-01T19:04:25.714Z` | `switch_started` | atomic cutover blue (0.0.1-SNAPSHOT-5a4deb8) -> green (local) |
| `2027-01-01T19:04:30.114Z` | `switched_to_candidate` | 100% public traffic routed to green (local) in 4s; blue warm in standby |
| `2027-01-01T19:04:37.991Z` | `post_switch_validated` | public route validated on green (local) |
| `2027-01-01T19:05:07.579Z` | `promoted` | local live on green; previous slot blue (0.0.1-SNAPSHOT-5a4deb8) drained and scaled to 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsbg-k6` | 67 | 2.58 | 3.84 | 4.97 | 18.83 | 20.78 |
| `lmsbg_authnusers-blue.1.oqv3c1wr8pn1zvh2hv864nhoh` | 53 | 20.53 | 47.09 | 52.35 | 278.09 | 279.50 |
| `lmsbg_authnusers-blue.2.0ag4foskuws0722c4trql86g7` | 53 | 19.31 | 40.24 | 61.33 | 276.40 | 278.10 |
| `lmsbg_authnusers-green.1.02qmt8cjx77d0z334aqz34f3b` | 52 | 39.11 | 100.13 | 109.80 | 250.05 | 278.40 |
| `lmsbg_authnusers-green.2.k2t514j5dl5rmnh8n2kkzd2rd` | 52 | 37.69 | 97.42 | 102.69 | 249.98 | 277.50 |
| `lmsbg_postgres.1.nqrojoq8lj4oyaaqa1v3n8395` | 68 | 2.93 | 11.53 | 19.08 | 76.88 | 96.10 |
| `lmsbg_rabbitmq.1.hc760em9vevbfeya8xdjgzb4o` | 68 | 27.16 | 193.58 | 238.49 | 139.19 | 191.70 |
| `lmsbg_traefik.1.0zuk3ktiad0mo116j0ikdp4w4` | 68 | 5.97 | 16.32 | 83.24 | 25.69 | 33.82 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsbg_authnusers-blue` | 68 | 0–2 | 0–2 |
| `lmsbg_authnusers-green` | 68 | 0–2 | 0–2 |
| `lmsbg_postgres` | 68 | 1–1 | 1–1 |
| `lmsbg_rabbitmq` | 68 | 1–1 | 1–1 |
| `lmsbg_traefik` | 68 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8192/ping` | 139 | 139 | 100.00 | 14.80 | 31.00 |
