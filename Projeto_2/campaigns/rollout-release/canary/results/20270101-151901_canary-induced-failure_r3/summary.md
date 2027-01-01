# Resumo de Execução — `20270101-151933_canary-induced-failure_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `canary-induced-failure` (rep. `3`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T15:19:33Z` |
| Commit / Branch | `f76d771f2ca6` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1078 | 9.99 | 8.19 | 27.20 | 45.92 | 75.22 | 0.278 | 100.000 | 99.72 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1075`, `4xx=3`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.722 % (`4xx inesperados=3`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 109 | 109 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 1.2 | events.csv |
| TTR | 9.7 | events.csv |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T15:20:06.522Z` | `canary_started` | 2.0.2-2976eaf on green, live 2.0.2-fe3eee9 |
| `2027-01-01T15:20:39.885Z` | `candidate_ready` | 2 replicas per role UP in Traefik |
| `2027-01-01T15:20:42.915Z` | `fault_injected` | candidate with SERVER_MAXHTTPREQUESTHEADERSIZE exposed to 10 % |
| `2027-01-01T15:20:43.002Z` | `step_10` | 10 % of the requests on green |
| `2027-01-01T15:20:44.072Z` | `fault_detected` | release validation failed at 10 % |
| `2027-01-01T15:20:44.830Z` | `exposure_withdrawn` | weights 100 % blue (2.0.2-fe3eee9) |
| `2027-01-01T15:20:52.627Z` | `recovered` | 100 % on blue: no requests on the candidate since +2 s, live release validated |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6` | 50 | 2.58 | 3.57 | 4.80 | 20.73 | 22.38 |
| `lmscanary_authnusers.1.8wox3v9mf2mrwul79roh0hdjn` | 52 | 3.40 | 9.56 | 23.97 | 334.29 | 339.20 |
| `lmscanary_books-command-blue.1.l2by1ne640ng261dib37v69xg` | 52 | 4.32 | 9.45 | 15.87 | 386.92 | 391.80 |
| `lmscanary_books-command-blue.2.yiydu7r7t2oof4xd4nq254rmc` | 52 | 4.34 | 11.25 | 15.43 | 378.81 | 385.40 |
| `lmscanary_books-command-green.1.mf9m0v67ikxepvqkwm488vgt6` | 22 | 133.60 | 315.24 | 333.66 | 307.33 | 370.80 |
| `lmscanary_books-command-green.2.2r53in64pdbwdqamlpri1qcag` | 22 | 129.98 | 303.69 | 308.85 | 298.45 | 363.20 |
| `lmscanary_books-query-blue.1.il5hw9gyhvgpyaer7n0im0ynw` | 52 | 7.28 | 16.34 | 29.09 | 300.01 | 305.50 |
| `lmscanary_books-query-blue.2.5xaqd7zwxu6n4nofajd1qwqjz` | 52 | 6.65 | 15.17 | 21.10 | 297.03 | 303.40 |
| `lmscanary_books-query-green.1.v94n1l4bhmd8alh662otii4jv` | 22 | 107.46 | 308.55 | 312.71 | 236.27 | 266.60 |
| `lmscanary_books-query-green.2.yvssomrolj4n8gdpdgic854ui` | 22 | 113.85 | 381.04 | 383.92 | 249.50 | 290.60 |
| `lmscanary_mongo.1.r6tyc837z7unyhe18n23hn4xc` | 52 | 12.40 | 50.62 | 79.83 | 86.21 | 192.30 |
| `lmscanary_postgres.1.439mkjy7xd9wntcldg10gthd9` | 52 | 2.94 | 14.18 | 19.57 | 109.87 | 135.50 |
| `lmscanary_rabbitmq.1.kw4cpu397ddbhwb60y2m7q641` | 52 | 27.35 | 231.56 | 261.54 | 144.50 | 206.60 |
| `lmscanary_traefik.1.387wu5kfn4og3983fj28rcbn9` | 52 | 4.93 | 14.31 | 18.45 | 27.23 | 30.01 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 52 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 52 | 2–2 | 2–2 |
| `lmscanary_books-command-green` | 52 | 0–2 | 0–2 |
| `lmscanary_books-query-blue` | 52 | 2–2 | 2–2 |
| `lmscanary_books-query-green` | 52 | 0–2 | 0–2 |
| `lmscanary_mongo` | 52 | 1–1 | 1–1 |
| `lmscanary_postgres` | 52 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 52 | 1–1 | 1–1 |
| `lmscanary_traefik` | 52 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 109 | 109 | 100.00 | 11.13 | 24.83 |
