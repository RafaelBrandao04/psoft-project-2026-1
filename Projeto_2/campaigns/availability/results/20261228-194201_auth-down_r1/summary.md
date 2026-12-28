# Resumo de Execução — `20261228-194202_auth-down_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `auth-down` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T19:42:02Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1474 | 11.98 | 7.27 | 27.01 | 143.66 | 556.00 | 4.138 | 95.862 | 95.86 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1413`, `4xx=0`, `5xx=61`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 124 | 64 | 51.613 | 60 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 0.8 | primeira falha observada |
| TTR | 60.8 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T19:43:09.233Z` | `fault_injected` | all replicas of lms-authnusers killed and kept down for 40 s |
| `2026-12-28T19:43:49.171Z` | `dependency_returning` | authnusers started again (2 replica(s)) |
| `2026-12-28T19:44:10.050Z` | `dependency_back` | authnusers healthy |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 57 | 2.27 | 3.79 | 4.73 | 41.30 | 48.88 |
| `lmsavail_authnusers.1.u2h6oz85jzasmm6ynh3urkhe7` | 25 | 34.23 | 118.96 | 140.36 | 252.53 | 282.00 |
| `lmsavail_authnusers.1.z6mg7bx4kw36jtbgoggsgw2ld` | 15 | 8.60 | 15.82 | 16.04 | 266.33 | 270.40 |
| `lmsavail_authnusers.2.kd8kdhn9kch2tcpc10uwbvf7e` | 25 | 35.61 | 117.83 | 140.86 | 261.55 | 293.10 |
| `lmsavail_authnusers.2.m2ml1ft40fsuczmqcxid160kk` | 15 | 7.68 | 21.44 | 31.39 | 266.69 | 272.70 |
| `lmsavail_books-command.1.w75r54yliu2o7ukca83pjyv98` | 59 | 2.59 | 6.01 | 24.00 | 313.85 | 315.00 |
| `lmsavail_books-command.2.tzl747zcin3qu73h0jwzo3t2k` | 59 | 2.71 | 6.59 | 25.91 | 309.67 | 310.60 |
| `lmsavail_books-query.1.u2mez8v7qoryhwlhc52ycttgt` | 59 | 3.08 | 6.22 | 6.80 | 232.10 | 237.40 |
| `lmsavail_books-query.2.n5rldrnzoty1s1044nfiqzrwd` | 59 | 3.14 | 6.57 | 7.19 | 232.14 | 238.00 |
| `lmsavail_mongo.1.wlh1ff8e9fncoh3sb5v9pl6hb` | 59 | 3.24 | 5.19 | 7.32 | 93.63 | 98.43 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 59 | 2.44 | 8.05 | 8.74 | 161.11 | 174.90 |
| `lmsavail_rabbitmq.1.nac2l8im3xlju6togrq4pf2dm` | 59 | 6.54 | 5.46 | 243.48 | 146.88 | 151.60 |
| `lmsavail_readers.1.v8zdpawmnwycp1jlct3psjx9e` | 59 | 1.90 | 4.84 | 6.25 | 287.47 | 292.00 |
| `lmsavail_readers.2.pa333ras0akb8om5oici3okgb` | 59 | 1.99 | 5.54 | 6.03 | 270.69 | 271.70 |
| `lmsavail_traefik.1.qwa2juvllm6bvg2a3mv45n2v5` | 59 | 4.57 | 10.55 | 11.88 | 53.28 | 60.48 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 59 | 0–2 | 0–2 |
| `lmsavail_books-command` | 59 | 2–2 | 2–2 |
| `lmsavail_books-query` | 59 | 2–2 | 2–2 |
| `lmsavail_mongo` | 59 | 1–1 | 1–1 |
| `lmsavail_postgres` | 59 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 59 | 1–1 | 1–1 |
| `lmsavail_readers` | 59 | 2–2 | 2–2 |
| `lmsavail_traefik` | 59 | 1–1 | 1–1 |
