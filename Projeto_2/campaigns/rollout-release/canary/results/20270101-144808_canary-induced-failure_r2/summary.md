# Resumo de Execução — `20270101-144840_canary-induced-failure_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `canary-induced-failure` (rep. `2`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T14:48:40Z` |
| Commit / Branch | `f76d771f2ca6` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1075 | 9.98 | 8.09 | 28.12 | 45.89 | 85.10 | 0.279 | 100.000 | 99.72 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1072`, `4xx=3`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.721 % (`4xx inesperados=3`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 109 | 109 | 100.000 | 0 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 1.0 | events.csv |
| TTR | 9.4 | events.csv |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T14:49:13.383Z` | `canary_started` | 2.0.2-2976eaf on green, live 2.0.2-fe3eee9 |
| `2027-01-01T14:49:46.754Z` | `candidate_ready` | 2 replicas per role UP in Traefik |
| `2027-01-01T14:49:49.717Z` | `fault_injected` | candidate with SERVER_MAXHTTPREQUESTHEADERSIZE exposed to 10 % |
| `2027-01-01T14:49:49.805Z` | `step_10` | 10 % of the requests on green |
| `2027-01-01T14:49:50.696Z` | `fault_detected` | release validation failed at 10 % |
| `2027-01-01T14:49:51.470Z` | `exposure_withdrawn` | weights 100 % blue (2.0.2-fe3eee9) |
| `2027-01-01T14:49:59.166Z` | `recovered` | 100 % on blue: no requests on the candidate since +3 s, live release validated |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6` | 51 | 2.56 | 3.54 | 4.32 | 20.47 | 22.64 |
| `lmscanary_authnusers.1.pnjoxvh9gadc090iwgcofgc43` | 52 | 3.38 | 10.32 | 20.80 | 330.49 | 333.80 |
| `lmscanary_books-command-blue.1.4c2xlk9yw2g25tfeadpzgien3` | 52 | 4.97 | 13.19 | 18.43 | 391.24 | 398.40 |
| `lmscanary_books-command-blue.2.ww48nnu73tsliev7uh1j7g5tc` | 52 | 5.41 | 11.26 | 25.93 | 375.63 | 382.20 |
| `lmscanary_books-command-green.1.yddfl2k7o4uf0kadmilct34wl` | 22 | 131.13 | 332.16 | 386.54 | 302.56 | 366.80 |
| `lmscanary_books-command-green.2.7b0h5frkrtgubb4nnnyuwgvc2` | 22 | 127.88 | 306.29 | 381.37 | 312.45 | 383.30 |
| `lmscanary_books-query-blue.1.d7v5lv9smt6bbzj2eh1dwp1jg` | 52 | 7.09 | 13.85 | 23.97 | 305.27 | 315.10 |
| `lmscanary_books-query-blue.2.bctykvqamx2xdaegqe2m06q8v` | 52 | 7.27 | 16.50 | 27.78 | 296.67 | 306.20 |
| `lmscanary_books-query-green.1.q2sdzipn6rpgcdsx2x7c649zc` | 22 | 104.74 | 300.98 | 339.30 | 238.46 | 275.40 |
| `lmscanary_books-query-green.2.hq8iz6updbaex8fh06eqynt5u` | 22 | 102.32 | 308.10 | 323.62 | 238.74 | 306.60 |
| `lmscanary_mongo.1.1tvj2a5x5dm0f1x0zh31f4tsz` | 52 | 13.20 | 61.50 | 95.91 | 83.28 | 193.50 |
| `lmscanary_postgres.1.2to6fkfv93ht9y1ib05mjhgvk` | 52 | 3.04 | 10.29 | 30.66 | 108.92 | 137.40 |
| `lmscanary_rabbitmq.1.lqi4dkdw0h8tusl9z7rwycszg` | 52 | 19.17 | 186.78 | 236.66 | 150.90 | 210.80 |
| `lmscanary_traefik.1.apttnedxw86hl5fjex1sugnbf` | 52 | 4.51 | 10.15 | 20.55 | 27.28 | 30.96 |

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
| `gateway` | `http://localhost:8190/ping` | 108 | 108 | 100.00 | 11.34 | 25.69 |
