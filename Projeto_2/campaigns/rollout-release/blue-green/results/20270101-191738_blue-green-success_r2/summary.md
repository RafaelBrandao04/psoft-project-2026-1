# Resumo de Execução — `20270101-191812_blue-green-success_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `blue-green-success` (rep. `2`) |
| Ambiente / Orquestrador | `blue-green-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T19:18:12Z` |
| Commit / Branch | `e947b3f1ea8e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1375 | 9.96 | 13.54 | 320.09 | 417.50 | 666.61 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1375`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 139 | 139 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T19:18:47.361Z` | `blue_green_started` | candidate=local dark=green live=blue (0.0.1-SNAPSHOT-5a4deb8) |
| `2027-01-01T19:19:14.140Z` | `dark_ready` | slot green (local) healthy with 2/2 replicas |
| `2027-01-01T19:19:21.536Z` | `dark_validation_passed` | post-deploy validation (#46) passed on dark slot green (local) |
| `2027-01-01T19:19:21.703Z` | `switch_started` | atomic cutover blue (0.0.1-SNAPSHOT-5a4deb8) -> green (local) |
| `2027-01-01T19:19:26.216Z` | `switched_to_candidate` | 100% public traffic routed to green (local) in 5s; blue warm in standby |
| `2027-01-01T19:19:34.212Z` | `post_switch_validated` | public route validated on green (local) |
| `2027-01-01T19:20:03.930Z` | `promoted` | local live on green; previous slot blue (0.0.1-SNAPSHOT-5a4deb8) drained and scaled to 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsbg-k6` | 67 | 2.59 | 3.98 | 4.64 | 19.38 | 20.73 |
| `lmsbg_authnusers-blue.1.hftxctm1u24vyqsz3kh0zkevf` | 53 | 17.75 | 41.34 | 44.82 | 279.44 | 280.30 |
| `lmsbg_authnusers-blue.2.1rr5gk66i1mvdslk9vtnnnzay` | 53 | 18.50 | 40.70 | 48.59 | 281.70 | 282.70 |
| `lmsbg_authnusers-green.1.p0ltu37nikxislnbnbkez8fpk` | 52 | 38.74 | 96.31 | 100.94 | 251.35 | 278.30 |
| `lmsbg_authnusers-green.2.nz14qp27ad0og6rt310ljuhbr` | 52 | 38.67 | 97.72 | 102.60 | 251.05 | 279.40 |
| `lmsbg_postgres.1.ykij7nucqtvh78a3wyf5qu8q4` | 68 | 2.97 | 9.80 | 13.63 | 90.97 | 109.70 |
| `lmsbg_rabbitmq.1.bt5ysckqbjik6wtb3encp72fc` | 68 | 24.92 | 197.76 | 227.08 | 144.86 | 197.80 |
| `lmsbg_traefik.1.szemtfnlp7h3bkki9xhx7o98v` | 68 | 4.56 | 11.95 | 14.39 | 28.33 | 29.84 |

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
| `gateway` | `http://localhost:8192/ping` | 139 | 139 | 100.00 | 15.64 | 31.00 |
