# Resumo de Execução — `20270101-184240_staging-4replicas-peak_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-4replicas-peak` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T18:42:40Z` |
| Commit / Branch | `e91122513180` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 16792 | 138.48 | 65.00 | 930.75 | 2808.87 | 6700.65 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=16792`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 8 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 122 | 122 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.eq3trc42e8ivtm2mikw2z79jc` | 39 | 74.22 | 100.84 | 106.76 | 511.01 | 523.80 |
| `lms-staging_authnusers.2.tg7fadknnc08muleu7qtpd2ff` | 39 | 75.85 | 105.61 | 112.36 | 444.45 | 454.40 |
| `lms-staging_authnusers.3.abb1r44lna8tir3q4df8q6qdp` | 39 | 81.76 | 104.84 | 111.87 | 327.61 | 333.00 |
| `lms-staging_authnusers.4.02ql0yczfemfei2hdxk06j4tr` | 39 | 77.75 | 101.69 | 105.51 | 337.19 | 341.10 |
| `lms-staging_books-command.1.mgmx24y43hslgj7k40c5148zz` | 39 | 7.55 | 24.36 | 33.99 | 406.06 | 408.20 |
| `lms-staging_books-command.2.i8fezdcq9w1l8v9t0mf24tzav` | 39 | 9.70 | 20.54 | 73.48 | 388.16 | 395.10 |
| `lms-staging_books-query.1.vjwu2aslseal3fg9p0s7gsf14` | 39 | 33.33 | 50.24 | 60.60 | 357.56 | 358.50 |
| `lms-staging_books-query.2.w0ae8iaackdgtuqrxelbg89dt` | 39 | 33.39 | 45.96 | 63.87 | 393.72 | 396.30 |
| `lms-staging_gateway.1.jbfnxgod5e9t2hgqi5fjd0zwf` | 39 | 22.27 | 34.63 | 43.06 | 50.61 | 63.93 |
| `lms-staging_gateway.2.rroi7u625h9v2lscjaccssa2e` | 39 | 22.16 | 35.87 | 59.17 | 56.88 | 70.14 |
| `lms-staging_lendings.1.j7w2xorelhiu882m697w3k18s` | 39 | 5.22 | 11.62 | 15.70 | 330.47 | 331.00 |
| `lms-staging_lendings.2.qrw6gng3mpxm4prw20j7gwexk` | 39 | 6.62 | 17.29 | 65.17 | 369.04 | 369.60 |
| `lms-staging_mongo-books.1.0bpzo5pqqek3b9ztdh4bteq5g` | 39 | 26.51 | 57.50 | 85.80 | 278.45 | 364.00 |
| `lms-staging_postgres-books.1.p05lr9g3phwy07bkz3kboe5zr` | 39 | 5.78 | 17.06 | 17.55 | 58.00 | 62.11 |
| `lms-staging_postgres-lendings.1.shcnp01qima1jpfr2skye6sao` | 39 | 5.22 | 15.77 | 18.20 | 55.56 | 58.96 |
| `lms-staging_postgres-readers.1.iy7svc51af6scqi4e5349x4eb` | 39 | 3.04 | 13.27 | 17.61 | 69.55 | 71.98 |
| `lms-staging_postgres-users.1.t716dex56ldo4rm5s98iboskx` | 39 | 5.30 | 15.06 | 20.48 | 103.78 | 107.80 |
| `lms-staging_rabbitmq.1.tbzkmrz7tfgqvdwr8j0r8nth8` | 39 | 21.41 | 66.94 | 111.95 | 170.02 | 210.50 |
| `lms-staging_readers.1.vjhcv6xpqk4uoy8fobp30jtzv` | 39 | 4.04 | 9.48 | 30.33 | 334.33 | 335.60 |
| `lms-staging_readers.2.nclpm8obprwjhd8ialegtgrw2` | 39 | 3.70 | 9.25 | 11.54 | 358.57 | 360.20 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 39 | 4–4 | 4–4 |
| `lms-staging_books-command` | 39 | 2–2 | 2–2 |
| `lms-staging_books-query` | 39 | 2–2 | 2–2 |
| `lms-staging_gateway` | 39 | 2–2 | 2–2 |
| `lms-staging_lendings` | 39 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 39 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 39 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 39 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 39 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 39 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 39 | 1–1 | 1–1 |
| `lms-staging_readers` | 39 | 2–2 | 2–2 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 63 | 63 | 100.00 | 120.89 | 311.40 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 63 | 63 | 100.00 | 88.84 | 275.70 |
| `lms-authnusers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 63 | 63 | 100.00 | 56.84 | 201.40 |
| `lms-authnusers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 63 | 63 | 100.00 | 63.17 | 214.30 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 63 | 63 | 100.00 | 48.81 | 94.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 63 | 63 | 100.00 | 47.51 | 136.30 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 63 | 63 | 100.00 | 82.17 | 273.20 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 63 | 63 | 100.00 | 69.40 | 233.40 |
| `lms-lendings_11` | `http://127.0.0.1:8311/actuator/health/readiness` | 63 | 63 | 100.00 | 78.06 | 183.30 |
| `lms-lendings_12` | `http://127.0.0.1:8312/actuator/health/readiness` | 63 | 63 | 100.00 | 39.68 | 94.00 |
| `lms-readers_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 63 | 63 | 100.00 | 45.17 | 139.40 |
| `lms-readers_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 63 | 63 | 100.00 | 46.35 | 138.50 |
