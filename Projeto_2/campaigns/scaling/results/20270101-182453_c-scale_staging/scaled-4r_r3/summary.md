# Resumo de Execução — `20270101-184622_staging-4replicas-peak_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-4replicas-peak` (rep. `3`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T18:46:22Z` |
| Commit / Branch | `e91122513180` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 16789 | 138.66 | 66.86 | 774.64 | 2915.65 | 7015.16 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=16789`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 5 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 122 | 122 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.eq3trc42e8ivtm2mikw2z79jc` | 39 | 70.98 | 93.00 | 102.35 | 509.36 | 515.20 |
| `lms-staging_authnusers.2.tg7fadknnc08muleu7qtpd2ff` | 39 | 71.32 | 93.38 | 94.40 | 443.68 | 445.30 |
| `lms-staging_authnusers.3.abb1r44lna8tir3q4df8q6qdp` | 39 | 80.35 | 100.40 | 104.52 | 332.83 | 345.10 |
| `lms-staging_authnusers.4.02ql0yczfemfei2hdxk06j4tr` | 39 | 75.32 | 102.28 | 111.15 | 342.51 | 346.20 |
| `lms-staging_books-command.1.mgmx24y43hslgj7k40c5148zz` | 39 | 7.79 | 16.82 | 22.11 | 407.68 | 409.70 |
| `lms-staging_books-command.2.i8fezdcq9w1l8v9t0mf24tzav` | 39 | 9.45 | 22.44 | 46.14 | 389.66 | 392.70 |
| `lms-staging_books-query.1.vjwu2aslseal3fg9p0s7gsf14` | 39 | 32.28 | 42.31 | 49.37 | 358.00 | 360.20 |
| `lms-staging_books-query.2.w0ae8iaackdgtuqrxelbg89dt` | 39 | 34.31 | 49.56 | 55.07 | 394.13 | 396.70 |
| `lms-staging_gateway.1.jbfnxgod5e9t2hgqi5fjd0zwf` | 39 | 21.54 | 40.74 | 46.79 | 49.78 | 65.70 |
| `lms-staging_gateway.2.rroi7u625h9v2lscjaccssa2e` | 39 | 22.90 | 38.11 | 40.17 | 56.55 | 69.83 |
| `lms-staging_lendings.1.j7w2xorelhiu882m697w3k18s` | 39 | 5.53 | 13.20 | 18.21 | 331.45 | 332.10 |
| `lms-staging_lendings.2.qrw6gng3mpxm4prw20j7gwexk` | 39 | 5.52 | 13.73 | 20.74 | 369.38 | 370.70 |
| `lms-staging_mongo-books.1.0bpzo5pqqek3b9ztdh4bteq5g` | 39 | 26.61 | 72.50 | 90.78 | 279.11 | 371.70 |
| `lms-staging_postgres-books.1.p05lr9g3phwy07bkz3kboe5zr` | 39 | 5.33 | 15.49 | 20.24 | 57.69 | 62.41 |
| `lms-staging_postgres-lendings.1.shcnp01qima1jpfr2skye6sao` | 39 | 6.78 | 20.30 | 25.24 | 55.13 | 56.94 |
| `lms-staging_postgres-readers.1.iy7svc51af6scqi4e5349x4eb` | 39 | 3.39 | 13.82 | 14.93 | 69.40 | 72.08 |
| `lms-staging_postgres-users.1.t716dex56ldo4rm5s98iboskx` | 39 | 5.25 | 15.88 | 16.27 | 101.73 | 105.60 |
| `lms-staging_rabbitmq.1.tbzkmrz7tfgqvdwr8j0r8nth8` | 39 | 28.49 | 63.96 | 213.61 | 173.35 | 212.20 |
| `lms-staging_readers.1.vjhcv6xpqk4uoy8fobp30jtzv` | 39 | 3.55 | 9.42 | 15.43 | 334.79 | 335.70 |
| `lms-staging_readers.2.nclpm8obprwjhd8ialegtgrw2` | 39 | 2.66 | 7.43 | 9.03 | 358.96 | 360.30 |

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
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 63 | 63 | 100.00 | 96.84 | 262.90 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 62 | 62 | 100.00 | 71.77 | 202.25 |
| `lms-authnusers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 62 | 62 | 100.00 | 45.69 | 139.40 |
| `lms-authnusers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 62 | 62 | 100.00 | 60.34 | 155.40 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 63 | 63 | 100.00 | 51.78 | 109.90 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 63 | 63 | 100.00 | 49.14 | 108.40 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 63 | 63 | 100.00 | 69.60 | 183.30 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 63 | 63 | 100.00 | 73.25 | 215.90 |
| `lms-lendings_11` | `http://127.0.0.1:8311/actuator/health/readiness` | 62 | 62 | 100.00 | 42.71 | 123.45 |
| `lms-lendings_12` | `http://127.0.0.1:8312/actuator/health/readiness` | 62 | 62 | 100.00 | 43.26 | 94.00 |
| `lms-readers_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 62 | 62 | 100.00 | 37.50 | 94.00 |
| `lms-readers_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 62 | 62 | 100.00 | 31.84 | 78.00 |
