# Resumo de Execução — `20270101-183903_staging-4replicas-peak_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-4replicas-peak` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T18:39:03Z` |
| Commit / Branch | `e91122513180` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 16793 | 138.81 | 63.41 | 1128.10 | 4271.81 | 9492.80 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=16793`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 10 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 121 | 121 | 100.000 | 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.eq3trc42e8ivtm2mikw2z79jc` | 37 | 74.57 | 100.61 | 101.82 | 508.36 | 518.80 |
| `lms-staging_authnusers.2.tg7fadknnc08muleu7qtpd2ff` | 37 | 78.42 | 100.78 | 104.37 | 442.23 | 447.40 |
| `lms-staging_authnusers.3.abb1r44lna8tir3q4df8q6qdp` | 37 | 83.76 | 103.85 | 106.20 | 315.06 | 322.20 |
| `lms-staging_authnusers.4.02ql0yczfemfei2hdxk06j4tr` | 37 | 86.31 | 104.66 | 106.83 | 325.39 | 332.80 |
| `lms-staging_books-command.1.mgmx24y43hslgj7k40c5148zz` | 37 | 8.46 | 29.25 | 50.11 | 405.01 | 408.00 |
| `lms-staging_books-command.2.i8fezdcq9w1l8v9t0mf24tzav` | 37 | 6.63 | 11.48 | 25.36 | 386.87 | 388.70 |
| `lms-staging_books-query.1.vjwu2aslseal3fg9p0s7gsf14` | 37 | 34.75 | 49.42 | 80.04 | 357.15 | 360.40 |
| `lms-staging_books-query.2.w0ae8iaackdgtuqrxelbg89dt` | 37 | 32.70 | 46.16 | 47.27 | 392.79 | 394.10 |
| `lms-staging_gateway.1.jbfnxgod5e9t2hgqi5fjd0zwf` | 37 | 22.26 | 35.17 | 40.69 | 52.22 | 64.69 |
| `lms-staging_gateway.2.rroi7u625h9v2lscjaccssa2e` | 37 | 22.01 | 33.95 | 54.93 | 61.12 | 83.93 |
| `lms-staging_lendings.1.j7w2xorelhiu882m697w3k18s` | 37 | 5.59 | 11.28 | 19.10 | 329.70 | 332.30 |
| `lms-staging_lendings.2.qrw6gng3mpxm4prw20j7gwexk` | 37 | 5.24 | 12.18 | 16.27 | 368.61 | 371.80 |
| `lms-staging_mongo-books.1.0bpzo5pqqek3b9ztdh4bteq5g` | 37 | 24.34 | 57.75 | 64.59 | 272.28 | 365.80 |
| `lms-staging_postgres-books.1.p05lr9g3phwy07bkz3kboe5zr` | 37 | 5.87 | 18.45 | 22.98 | 57.69 | 62.01 |
| `lms-staging_postgres-lendings.1.shcnp01qima1jpfr2skye6sao` | 37 | 3.11 | 15.34 | 17.31 | 55.32 | 56.90 |
| `lms-staging_postgres-readers.1.iy7svc51af6scqi4e5349x4eb` | 37 | 3.89 | 15.93 | 18.57 | 69.41 | 70.38 |
| `lms-staging_postgres-users.1.t716dex56ldo4rm5s98iboskx` | 37 | 5.00 | 18.51 | 18.84 | 102.44 | 105.40 |
| `lms-staging_rabbitmq.1.tbzkmrz7tfgqvdwr8j0r8nth8` | 37 | 20.24 | 64.92 | 87.03 | 170.15 | 212.70 |
| `lms-staging_readers.1.vjhcv6xpqk4uoy8fobp30jtzv` | 37 | 4.70 | 10.11 | 53.58 | 334.17 | 341.00 |
| `lms-staging_readers.2.nclpm8obprwjhd8ialegtgrw2` | 37 | 2.68 | 7.72 | 12.19 | 358.32 | 358.80 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 37 | 4–4 | 4–4 |
| `lms-staging_books-command` | 37 | 2–2 | 2–2 |
| `lms-staging_books-query` | 37 | 2–2 | 2–2 |
| `lms-staging_gateway` | 37 | 2–2 | 2–2 |
| `lms-staging_lendings` | 37 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 37 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 37 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 37 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 37 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 37 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 37 | 1–1 | 1–1 |
| `lms-staging_readers` | 37 | 2–2 | 2–2 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 62 | 62 | 100.00 | 199.68 | 591.45 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 62 | 62 | 100.00 | 197.44 | 514.25 |
| `lms-authnusers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 62 | 62 | 100.00 | 53.00 | 140.20 |
| `lms-authnusers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 62 | 62 | 100.00 | 67.24 | 201.45 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 62 | 62 | 100.00 | 46.32 | 63.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 62 | 62 | 100.00 | 48.55 | 109.95 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 62 | 62 | 100.00 | 75.85 | 232.65 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 62 | 62 | 100.00 | 74.87 | 246.85 |
| `lms-lendings_11` | `http://127.0.0.1:8311/actuator/health/readiness` | 62 | 62 | 100.00 | 42.68 | 92.25 |
| `lms-lendings_12` | `http://127.0.0.1:8312/actuator/health/readiness` | 62 | 62 | 100.00 | 41.85 | 93.00 |
| `lms-readers_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 62 | 62 | 100.00 | 32.98 | 77.20 |
| `lms-readers_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 62 | 62 | 100.00 | 37.15 | 78.00 |
