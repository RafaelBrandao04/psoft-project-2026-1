# Resumo de Execução — `20270101-183326_staging-2replicas-peak_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-2replicas-peak` (rep. `3`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T18:33:26Z` |
| Commit / Branch | `e91122513180` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 16586 | 110.38 | 28.76 | 19855.75 | 31928.14 | 34583.30 | 0.657 | 99.343 | 99.34 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=16477`, `4xx=0`, `5xx=109`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.343 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 199 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 150 | 97 | 64.667 | 13 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.eq3trc42e8ivtm2mikw2z79jc` | 57 | 101.49 | 110.56 | 117.96 | 489.69 | 506.10 |
| `lms-staging_authnusers.2.tg7fadknnc08muleu7qtpd2ff` | 57 | 102.60 | 111.08 | 113.92 | 436.94 | 460.80 |
| `lms-staging_books-command.1.mgmx24y43hslgj7k40c5148zz` | 57 | 9.19 | 35.37 | 61.67 | 403.16 | 407.70 |
| `lms-staging_books-command.2.i8fezdcq9w1l8v9t0mf24tzav` | 57 | 7.26 | 16.03 | 36.97 | 384.58 | 386.80 |
| `lms-staging_books-query.1.vjwu2aslseal3fg9p0s7gsf14` | 57 | 28.30 | 65.74 | 78.83 | 356.39 | 361.60 |
| `lms-staging_books-query.2.w0ae8iaackdgtuqrxelbg89dt` | 57 | 31.18 | 73.74 | 93.70 | 391.53 | 392.80 |
| `lms-staging_gateway.1.jbfnxgod5e9t2hgqi5fjd0zwf` | 57 | 17.77 | 37.14 | 43.16 | 79.13 | 96.66 |
| `lms-staging_gateway.2.rroi7u625h9v2lscjaccssa2e` | 57 | 17.24 | 37.93 | 51.21 | 85.86 | 108.70 |
| `lms-staging_lendings.1.j7w2xorelhiu882m697w3k18s` | 57 | 6.89 | 26.85 | 63.73 | 327.46 | 329.60 |
| `lms-staging_lendings.2.qrw6gng3mpxm4prw20j7gwexk` | 57 | 4.01 | 10.84 | 11.93 | 366.81 | 367.70 |
| `lms-staging_mongo-books.1.0bpzo5pqqek3b9ztdh4bteq5g` | 57 | 20.29 | 76.35 | 90.80 | 259.67 | 359.40 |
| `lms-staging_postgres-books.1.p05lr9g3phwy07bkz3kboe5zr` | 57 | 4.48 | 18.39 | 28.52 | 56.81 | 58.00 |
| `lms-staging_postgres-lendings.1.shcnp01qima1jpfr2skye6sao` | 57 | 4.76 | 18.80 | 25.62 | 53.81 | 57.21 |
| `lms-staging_postgres-readers.1.iy7svc51af6scqi4e5349x4eb` | 57 | 3.54 | 12.04 | 20.24 | 68.17 | 70.16 |
| `lms-staging_postgres-users.1.t716dex56ldo4rm5s98iboskx` | 57 | 3.98 | 15.33 | 23.82 | 60.53 | 64.74 |
| `lms-staging_rabbitmq.1.tbzkmrz7tfgqvdwr8j0r8nth8` | 57 | 21.66 | 114.94 | 249.84 | 159.67 | 211.80 |
| `lms-staging_readers.1.vjhcv6xpqk4uoy8fobp30jtzv` | 57 | 2.81 | 7.17 | 12.48 | 333.38 | 334.30 |
| `lms-staging_readers.2.nclpm8obprwjhd8ialegtgrw2` | 57 | 3.77 | 8.82 | 49.92 | 358.36 | 361.70 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 57 | 2–2 | 2–2 |
| `lms-staging_books-command` | 57 | 2–2 | 2–2 |
| `lms-staging_books-query` | 57 | 2–2 | 2–2 |
| `lms-staging_gateway` | 57 | 2–2 | 2–2 |
| `lms-staging_lendings` | 57 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 57 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 57 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 57 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 57 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 57 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 57 | 1–1 | 1–1 |
| `lms-staging_readers` | 57 | 2–2 | 2–2 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 78 | 78 | 100.00 | 111.79 | 273.05 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 77 | 77 | 100.00 | 108.32 | 285.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 78 | 78 | 100.00 | 39.45 | 98.65 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 78 | 78 | 100.00 | 41.77 | 95.40 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 78 | 78 | 100.00 | 53.26 | 177.15 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 78 | 78 | 100.00 | 50.10 | 149.45 |
| `lms-lendings_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 77 | 77 | 100.00 | 25.49 | 81.20 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 77 | 77 | 100.00 | 25.04 | 66.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 77 | 77 | 100.00 | 22.87 | 63.00 |
| `lms-readers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 77 | 77 | 100.00 | 32.26 | 79.00 |
