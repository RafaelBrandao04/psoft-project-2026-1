# Resumo de Execução — `20270101-185155_staging-2replicas-control-after_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-2replicas-control-after` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T18:51:55Z` |
| Commit / Branch | `e91122513180` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 16652 | 110.94 | 29.23 | 17597.74 | 31600.18 | 34397.70 | 0.402 | 99.598 | 99.60 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=16585`, `4xx=0`, `5xx=67`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 99.598 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 141 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 151 | 111 | 73.510 | 7 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.eq3trc42e8ivtm2mikw2z79jc` | 54 | 99.82 | 110.95 | 116.87 | 520.42 | 535.50 |
| `lms-staging_authnusers.2.tg7fadknnc08muleu7qtpd2ff` | 54 | 100.28 | 111.27 | 113.86 | 450.09 | 457.10 |
| `lms-staging_books-command.1.mgmx24y43hslgj7k40c5148zz` | 54 | 8.61 | 39.98 | 61.33 | 410.10 | 416.80 |
| `lms-staging_books-command.2.i8fezdcq9w1l8v9t0mf24tzav` | 54 | 5.60 | 13.40 | 32.49 | 391.16 | 392.40 |
| `lms-staging_books-query.1.vjwu2aslseal3fg9p0s7gsf14` | 54 | 26.88 | 54.20 | 92.22 | 359.31 | 380.80 |
| `lms-staging_books-query.2.w0ae8iaackdgtuqrxelbg89dt` | 54 | 24.66 | 44.08 | 46.20 | 394.40 | 395.30 |
| `lms-staging_gateway.1.jbfnxgod5e9t2hgqi5fjd0zwf` | 54 | 17.46 | 37.04 | 40.72 | 73.87 | 96.35 |
| `lms-staging_gateway.2.rroi7u625h9v2lscjaccssa2e` | 54 | 17.95 | 36.30 | 44.01 | 81.20 | 99.24 |
| `lms-staging_lendings.1.j7w2xorelhiu882m697w3k18s` | 54 | 3.69 | 8.79 | 13.52 | 333.34 | 335.00 |
| `lms-staging_lendings.2.qrw6gng3mpxm4prw20j7gwexk` | 54 | 3.72 | 9.57 | 10.41 | 370.03 | 371.70 |
| `lms-staging_mongo-books.1.0bpzo5pqqek3b9ztdh4bteq5g` | 54 | 21.58 | 70.08 | 98.98 | 269.74 | 374.00 |
| `lms-staging_postgres-books.1.p05lr9g3phwy07bkz3kboe5zr` | 54 | 5.23 | 17.86 | 21.51 | 58.70 | 60.27 |
| `lms-staging_postgres-lendings.1.shcnp01qima1jpfr2skye6sao` | 54 | 3.21 | 15.15 | 20.79 | 55.70 | 59.85 |
| `lms-staging_postgres-readers.1.iy7svc51af6scqi4e5349x4eb` | 54 | 3.65 | 14.88 | 18.07 | 69.63 | 73.82 |
| `lms-staging_postgres-users.1.t716dex56ldo4rm5s98iboskx` | 54 | 4.30 | 18.10 | 26.06 | 60.65 | 62.07 |
| `lms-staging_rabbitmq.1.tbzkmrz7tfgqvdwr8j0r8nth8` | 54 | 26.84 | 147.99 | 216.11 | 163.96 | 218.90 |
| `lms-staging_readers.1.vjhcv6xpqk4uoy8fobp30jtzv` | 54 | 3.62 | 9.42 | 22.36 | 335.73 | 341.20 |
| `lms-staging_readers.2.nclpm8obprwjhd8ialegtgrw2` | 54 | 2.68 | 7.62 | 12.99 | 359.99 | 361.40 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 54 | 2–2 | 2–2 |
| `lms-staging_books-command` | 54 | 2–2 | 2–2 |
| `lms-staging_books-query` | 54 | 2–2 | 2–2 |
| `lms-staging_gateway` | 54 | 2–2 | 2–2 |
| `lms-staging_lendings` | 54 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 54 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 54 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 54 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 54 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 54 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 54 | 1–1 | 1–1 |
| `lms-staging_readers` | 54 | 2–2 | 2–2 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 77 | 77 | 100.00 | 122.57 | 234.60 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 77 | 77 | 100.00 | 123.58 | 365.60 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 77 | 77 | 100.00 | 38.62 | 66.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 77 | 77 | 100.00 | 42.42 | 87.40 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 77 | 77 | 100.00 | 41.88 | 82.00 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 77 | 77 | 100.00 | 43.27 | 97.00 |
| `lms-lendings_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 77 | 77 | 100.00 | 24.77 | 47.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 77 | 77 | 100.00 | 26.36 | 50.20 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 77 | 77 | 100.00 | 36.01 | 81.20 |
| `lms-readers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 77 | 77 | 100.00 | 28.01 | 65.20 |
