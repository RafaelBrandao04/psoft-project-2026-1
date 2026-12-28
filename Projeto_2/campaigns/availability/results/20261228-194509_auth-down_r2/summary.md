# Resumo de Execução — `20261228-194510_auth-down_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `auth-down` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T19:45:10Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1435 | 11.97 | 7.10 | 23.73 | 141.43 | 502.65 | 4.042 | 95.958 | 95.96 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1377`, `4xx=0`, `5xx=58`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 121 | 64 | 52.893 | 56 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 0.0 | primeira falha observada |
| TTR | 57.5 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T19:46:17.500Z` | `fault_injected` | all replicas of lms-authnusers killed and kept down for 40 s |
| `2026-12-28T19:46:57.418Z` | `dependency_returning` | authnusers started again (2 replica(s)) |
| `2026-12-28T19:47:14.936Z` | `dependency_back` | authnusers healthy |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 56 | 2.26 | 3.18 | 4.26 | 42.89 | 50.12 |
| `lmsavail_authnusers.1.mqfwof0fly298p3fygc1cggse` | 23 | 36.41 | 119.98 | 149.86 | 232.66 | 259.50 |
| `lmsavail_authnusers.1.u2h6oz85jzasmm6ynh3urkhe7` | 15 | 7.38 | 15.09 | 16.01 | 283.50 | 284.70 |
| `lmsavail_authnusers.2.epd8xan2ahgiu2fx60bjokn8x` | 23 | 35.53 | 120.73 | 158.79 | 234.45 | 261.90 |
| `lmsavail_authnusers.2.kd8kdhn9kch2tcpc10uwbvf7e` | 15 | 9.29 | 17.46 | 18.10 | 291.72 | 292.40 |
| `lmsavail_books-command.1.w75r54yliu2o7ukca83pjyv98` | 57 | 2.25 | 6.19 | 8.16 | 315.39 | 320.20 |
| `lmsavail_books-command.2.tzl747zcin3qu73h0jwzo3t2k` | 57 | 2.08 | 5.96 | 7.97 | 310.88 | 312.80 |
| `lmsavail_books-query.1.u2mez8v7qoryhwlhc52ycttgt` | 57 | 2.96 | 6.73 | 7.59 | 232.65 | 238.20 |
| `lmsavail_books-query.2.n5rldrnzoty1s1044nfiqzrwd` | 57 | 2.98 | 6.36 | 7.05 | 232.87 | 237.90 |
| `lmsavail_mongo.1.wlh1ff8e9fncoh3sb5v9pl6hb` | 57 | 2.73 | 5.65 | 6.99 | 93.74 | 98.83 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 57 | 2.35 | 7.43 | 9.70 | 160.85 | 174.50 |
| `lmsavail_rabbitmq.1.nac2l8im3xlju6togrq4pf2dm` | 57 | 2.57 | 5.69 | 6.67 | 148.62 | 153.00 |
| `lmsavail_readers.1.v8zdpawmnwycp1jlct3psjx9e` | 57 | 1.85 | 4.66 | 5.71 | 287.86 | 288.90 |
| `lmsavail_readers.2.pa333ras0akb8om5oici3okgb` | 57 | 1.93 | 5.30 | 5.91 | 271.44 | 273.60 |
| `lmsavail_traefik.1.qwa2juvllm6bvg2a3mv45n2v5` | 57 | 4.56 | 10.24 | 14.03 | 56.06 | 58.14 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 57 | 0–2 | 0–2 |
| `lmsavail_books-command` | 57 | 2–2 | 2–2 |
| `lmsavail_books-query` | 57 | 2–2 | 2–2 |
| `lmsavail_mongo` | 57 | 1–1 | 1–1 |
| `lmsavail_postgres` | 57 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 57 | 1–1 | 1–1 |
| `lmsavail_readers` | 57 | 2–2 | 2–2 |
| `lmsavail_traefik` | 57 | 1–1 | 1–1 |
