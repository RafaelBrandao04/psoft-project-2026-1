# Resumo de Execução — `20270102-150702_blue-green-success_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `blue-green-success` (rep. `3`) |
| Ambiente / Orquestrador | `blue-green-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-02T15:07:02Z` |
| Commit / Branch | `11fbb34bf308` (`HEAD`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1529 | 9.98 | 33.31 | 457.58 | 662.74 | 1364.18 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1529`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 154 | 154 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-02T15:07:37.271Z` | `blue_green_started` | candidate=0.0.1-SNAPSHOT-9a8b65c@6acf16314bb9 dark=green live=blue (0.0.1-SNAPSHOT-5a4deb8@f10b7da6255f) |
| `2027-01-02T15:08:15.927Z` | `dark_ready` | slot green (0.0.1-SNAPSHOT-9a8b65c@6acf16314bb9) healthy with 2/2 replicas |
| `2027-01-02T15:08:23.487Z` | `dark_validation_passed` | post-deploy validation (#46) passed on dark slot green (0.0.1-SNAPSHOT-9a8b65c@6acf16314bb9) |
| `2027-01-02T15:08:23.735Z` | `switch_started` | atomic cutover blue (0.0.1-SNAPSHOT-5a4deb8@f10b7da6255f) -> green (0.0.1-SNAPSHOT-9a8b65c@6acf16314bb9) |
| `2027-01-02T15:08:27.441Z` | `switched_to_candidate` | 100% public traffic routed to green (0.0.1-SNAPSHOT-9a8b65c@6acf16314bb9) in 4s; blue warm in standby |
| `2027-01-02T15:08:38.300Z` | `post_switch_validated` | public route validated on green (0.0.1-SNAPSHOT-9a8b65c@6acf16314bb9) |
| `2027-01-02T15:09:08.553Z` | `promoted` | 0.0.1-SNAPSHOT-9a8b65c@6acf16314bb9 live on green; previous slot blue (0.0.1-SNAPSHOT-5a4deb8@f10b7da6255f) drained and scaled to 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsbg-k6` | 75 | 2.84 | 4.73 | 5.15 | 19.04 | 21.13 |
| `lmsbg_authnusers-blue.1.yd8chisuq32q6a8hegsspueh4` | 60 | 24.37 | 52.97 | 75.22 | 277.59 | 279.00 |
| `lmsbg_authnusers-blue.2.l18ic3llc8lndogu4g0z6nubo` | 60 | 24.54 | 56.90 | 83.14 | 278.08 | 279.40 |
| `lmsbg_authnusers-green.1.0nm1b80py6rf7euhaqxnglihk` | 59 | 47.01 | 99.64 | 106.14 | 246.66 | 278.90 |
| `lmsbg_authnusers-green.2.i3tegppu2vc7b0h5b2guufh0y` | 59 | 44.11 | 100.43 | 105.12 | 247.00 | 278.90 |
| `lmsbg_postgres.1.jstekys5pq3cvk5unr8yq0y65` | 75 | 3.26 | 11.14 | 16.86 | 100.87 | 119.00 |
| `lmsbg_rabbitmq.1.ctco7x8r2xoh81nzf3u4pxpmp` | 75 | 27.98 | 209.45 | 243.45 | 176.68 | 229.60 |
| `lmsbg_traefik.1.581w478pcg6cguai5vi9pke8l` | 75 | 33.47 | 100.35 | 109.48 | 84.87 | 128.00 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsbg_authnusers-blue` | 75 | 0–2 | 0–2 |
| `lmsbg_authnusers-green` | 75 | 0–2 | 0–2 |
| `lmsbg_postgres` | 75 | 1–1 | 1–1 |
| `lmsbg_rabbitmq` | 75 | 1–1 | 1–1 |
| `lmsbg_traefik` | 75 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8192/ping` | 155 | 155 | 100.00 | 40.12 | 140.30 |
