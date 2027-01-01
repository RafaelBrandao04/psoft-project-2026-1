# Resumo de Execução — `20270101-182508_staging-2replicas-peak_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-2replicas-peak` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T18:25:08Z` |
| Commit / Branch | `e91122513180` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 15891 | 105.77 | 525.43 | 30088.51 | 33812.66 | 39821.31 | 2.309 | 97.691 | 97.69 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=15524`, `4xx=0`, `5xx=367`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 97.691 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 886 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 151 | 67 | 44.371 | 30 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.eq3trc42e8ivtm2mikw2z79jc` | 47 | 95.46 | 111.93 | 124.62 | 429.70 | 471.40 |
| `lms-staging_authnusers.2.tg7fadknnc08muleu7qtpd2ff` | 47 | 95.26 | 108.28 | 129.79 | 376.22 | 417.00 |
| `lms-staging_books-command.1.mgmx24y43hslgj7k40c5148zz` | 47 | 17.15 | 38.83 | 71.66 | 396.42 | 403.50 |
| `lms-staging_books-command.2.i8fezdcq9w1l8v9t0mf24tzav` | 47 | 20.05 | 51.58 | 60.55 | 378.44 | 385.00 |
| `lms-staging_books-query.1.vjwu2aslseal3fg9p0s7gsf14` | 47 | 63.16 | 99.21 | 103.25 | 346.91 | 360.10 |
| `lms-staging_books-query.2.w0ae8iaackdgtuqrxelbg89dt` | 47 | 65.95 | 101.00 | 116.09 | 382.17 | 404.90 |
| `lms-staging_gateway.1.jbfnxgod5e9t2hgqi5fjd0zwf` | 47 | 18.42 | 35.57 | 36.89 | 105.83 | 124.90 |
| `lms-staging_gateway.2.rroi7u625h9v2lscjaccssa2e` | 47 | 19.63 | 39.42 | 54.56 | 102.56 | 124.10 |
| `lms-staging_lendings.1.j7w2xorelhiu882m697w3k18s` | 47 | 14.45 | 44.12 | 53.31 | 321.71 | 327.80 |
| `lms-staging_lendings.2.qrw6gng3mpxm4prw20j7gwexk` | 47 | 13.66 | 40.89 | 62.58 | 361.12 | 368.60 |
| `lms-staging_mongo-books.1.0bpzo5pqqek3b9ztdh4bteq5g` | 47 | 24.39 | 57.36 | 74.03 | 268.51 | 355.90 |
| `lms-staging_postgres-books.1.p05lr9g3phwy07bkz3kboe5zr` | 47 | 4.91 | 19.11 | 20.35 | 55.19 | 57.27 |
| `lms-staging_postgres-lendings.1.shcnp01qima1jpfr2skye6sao` | 47 | 3.37 | 17.10 | 19.85 | 53.64 | 59.12 |
| `lms-staging_postgres-readers.1.iy7svc51af6scqi4e5349x4eb` | 47 | 3.83 | 17.86 | 29.03 | 67.94 | 70.66 |
| `lms-staging_postgres-users.1.t716dex56ldo4rm5s98iboskx` | 47 | 5.63 | 20.37 | 25.43 | 59.04 | 62.64 |
| `lms-staging_rabbitmq.1.tbzkmrz7tfgqvdwr8j0r8nth8` | 47 | 26.44 | 86.39 | 142.27 | 164.74 | 207.40 |
| `lms-staging_readers.1.vjhcv6xpqk4uoy8fobp30jtzv` | 47 | 12.88 | 54.15 | 90.26 | 331.58 | 342.20 |
| `lms-staging_readers.2.nclpm8obprwjhd8ialegtgrw2` | 47 | 7.73 | 35.49 | 50.78 | 357.14 | 366.40 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 47 | 2–2 | 2–2 |
| `lms-staging_books-command` | 47 | 2–2 | 2–2 |
| `lms-staging_books-query` | 47 | 2–2 | 2–2 |
| `lms-staging_gateway` | 47 | 2–2 | 2–2 |
| `lms-staging_lendings` | 47 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 47 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 47 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 47 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 47 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 47 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 47 | 1–1 | 1–1 |
| `lms-staging_readers` | 47 | 2–2 | 2–2 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 78 | 76 | 97.44 | 237.05 | 957.65 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 78 | 77 | 98.72 | 182.46 | 409.10 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 78 | 78 | 100.00 | 54.97 | 149.45 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 78 | 78 | 100.00 | 55.38 | 158.40 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 78 | 72 | 92.31 | 616.74 | 2002.25 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 78 | 78 | 100.00 | 262.73 | 970.55 |
| `lms-lendings_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 78 | 78 | 100.00 | 52.56 | 127.40 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 78 | 78 | 100.00 | 57.81 | 143.25 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 78 | 78 | 100.00 | 38.13 | 96.40 |
| `lms-readers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 78 | 78 | 100.00 | 43.18 | 109.15 |
