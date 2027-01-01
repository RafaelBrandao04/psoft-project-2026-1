# Resumo de Execução — `20270101-203050_blue-green-success_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `blue-green-success` (rep. `1`) |
| Ambiente / Orquestrador | `blue-green-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T20:30:50Z` |
| Commit / Branch | `61286c7bab74` (`HEAD`, dirty=`True`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1405 | 9.97 | 14.30 | 298.63 | 463.06 | 779.39 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1405`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 141 | 141 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T20:31:25.648Z` | `blue_green_started` | candidate=local dark=green live=blue (0.0.1-SNAPSHOT-5a4deb8) |
| `2027-01-01T20:31:52.807Z` | `dark_ready` | slot green (local) healthy with 2/2 replicas |
| `2027-01-01T20:32:00.140Z` | `dark_validation_passed` | post-deploy validation (#46) passed on dark slot green (local) |
| `2027-01-01T20:32:00.382Z` | `switch_started` | atomic cutover blue (0.0.1-SNAPSHOT-5a4deb8) -> green (local) |
| `2027-01-01T20:32:05.176Z` | `switched_to_candidate` | 100% public traffic routed to green (local) in 5s; blue warm in standby |
| `2027-01-01T20:32:14.428Z` | `post_switch_validated` | public route validated on green (local) |
| `2027-01-01T20:32:44.898Z` | `promoted` | local live on green; previous slot blue (0.0.1-SNAPSHOT-5a4deb8) drained and scaled to 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsbg-k6` | 68 | 2.69 | 4.61 | 5.41 | 18.87 | 20.65 |
| `lmsbg_authnusers-blue.1.kyc03v6qqod2tax5j276gm90m` | 54 | 18.68 | 43.76 | 57.85 | 276.58 | 279.10 |
| `lmsbg_authnusers-blue.2.z65dh60ganlzw9ty8drbvik8y` | 54 | 19.29 | 44.32 | 55.43 | 277.52 | 280.00 |
| `lmsbg_authnusers-green.1.smmh5ku764x92fbh2udxqa8kj` | 53 | 38.13 | 96.27 | 99.33 | 251.65 | 278.20 |
| `lmsbg_authnusers-green.2.zn8ftxpy07m0t0uwfq3almnmo` | 53 | 36.72 | 97.88 | 99.61 | 251.74 | 279.10 |
| `lmsbg_postgres.1.jm5wgrbe0293sq24tt5fm7qzu` | 69 | 2.68 | 8.75 | 15.53 | 74.45 | 93.02 |
| `lmsbg_rabbitmq.1.n6dyhc96fti6hjvr83r0c6u02` | 69 | 27.09 | 194.02 | 244.57 | 133.02 | 186.30 |
| `lmsbg_traefik.1.xf9xj9a57kybbcd82c84m98uw` | 69 | 4.85 | 11.71 | 25.60 | 25.16 | 26.81 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsbg_authnusers-blue` | 69 | 0–2 | 0–2 |
| `lmsbg_authnusers-green` | 69 | 0–2 | 0–2 |
| `lmsbg_postgres` | 69 | 1–1 | 1–1 |
| `lmsbg_rabbitmq` | 69 | 1–1 | 1–1 |
| `lmsbg_traefik` | 69 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8192/ping` | 143 | 143 | 100.00 | 11.07 | 32.00 |
