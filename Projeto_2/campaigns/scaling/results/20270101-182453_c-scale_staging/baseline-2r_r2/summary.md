# Resumo de Execução — `20270101-182918_staging-2replicas-peak_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `load` / `staging-2replicas-peak` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T18:29:18Z` |
| Commit / Branch | `e91122513180` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 16566 | 110.02 | 66.98 | 25274.02 | 32457.29 | 35245.72 | 1.171 | 98.829 | 98.83 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=16372`, `4xx=0`, `5xx=194`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 98.829 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 213 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 151 | 75 | 49.669 | 13 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-staging_authnusers.1.eq3trc42e8ivtm2mikw2z79jc` | 51 | 100.03 | 108.34 | 123.97 | 469.63 | 487.70 |
| `lms-staging_authnusers.2.tg7fadknnc08muleu7qtpd2ff` | 51 | 99.66 | 108.53 | 115.95 | 416.27 | 429.10 |
| `lms-staging_books-command.1.mgmx24y43hslgj7k40c5148zz` | 51 | 14.72 | 52.06 | 92.41 | 400.77 | 404.80 |
| `lms-staging_books-command.2.i8fezdcq9w1l8v9t0mf24tzav` | 51 | 11.66 | 29.25 | 54.47 | 381.87 | 385.60 |
| `lms-staging_books-query.1.vjwu2aslseal3fg9p0s7gsf14` | 51 | 55.38 | 92.03 | 95.91 | 356.16 | 370.40 |
| `lms-staging_books-query.2.w0ae8iaackdgtuqrxelbg89dt` | 51 | 53.15 | 96.57 | 101.64 | 389.55 | 415.10 |
| `lms-staging_gateway.1.jbfnxgod5e9t2hgqi5fjd0zwf` | 51 | 18.13 | 34.97 | 39.12 | 81.94 | 96.96 |
| `lms-staging_gateway.2.rroi7u625h9v2lscjaccssa2e` | 51 | 18.14 | 38.13 | 47.13 | 92.82 | 108.80 |
| `lms-staging_lendings.1.j7w2xorelhiu882m697w3k18s` | 51 | 8.30 | 40.08 | 49.41 | 324.80 | 326.30 |
| `lms-staging_lendings.2.qrw6gng3mpxm4prw20j7gwexk` | 51 | 8.45 | 29.36 | 60.32 | 364.58 | 371.30 |
| `lms-staging_mongo-books.1.0bpzo5pqqek3b9ztdh4bteq5g` | 51 | 22.50 | 73.02 | 98.54 | 258.79 | 361.70 |
| `lms-staging_postgres-books.1.p05lr9g3phwy07bkz3kboe5zr` | 51 | 5.04 | 16.55 | 21.79 | 56.31 | 58.52 |
| `lms-staging_postgres-lendings.1.shcnp01qima1jpfr2skye6sao` | 51 | 4.15 | 14.55 | 25.29 | 53.98 | 57.07 |
| `lms-staging_postgres-readers.1.iy7svc51af6scqi4e5349x4eb` | 51 | 3.73 | 15.12 | 19.77 | 68.28 | 71.14 |
| `lms-staging_postgres-users.1.t716dex56ldo4rm5s98iboskx` | 51 | 4.52 | 15.76 | 25.03 | 60.12 | 64.00 |
| `lms-staging_rabbitmq.1.tbzkmrz7tfgqvdwr8j0r8nth8` | 51 | 23.53 | 109.88 | 230.66 | 163.64 | 210.20 |
| `lms-staging_readers.1.vjhcv6xpqk4uoy8fobp30jtzv` | 51 | 7.15 | 39.25 | 50.68 | 332.13 | 337.60 |
| `lms-staging_readers.2.nclpm8obprwjhd8ialegtgrw2` | 51 | 6.31 | 24.28 | 35.52 | 357.72 | 362.10 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-staging_authnusers` | 51 | 2–2 | 2–2 |
| `lms-staging_books-command` | 51 | 2–2 | 2–2 |
| `lms-staging_books-query` | 51 | 2–2 | 2–2 |
| `lms-staging_gateway` | 51 | 2–2 | 2–2 |
| `lms-staging_lendings` | 51 | 2–2 | 2–2 |
| `lms-staging_mongo-books` | 51 | 1–1 | 1–1 |
| `lms-staging_postgres-books` | 51 | 1–1 | 1–1 |
| `lms-staging_postgres-lendings` | 51 | 1–1 | 1–1 |
| `lms-staging_postgres-readers` | 51 | 1–1 | 1–1 |
| `lms-staging_postgres-users` | 51 | 1–1 | 1–1 |
| `lms-staging_rabbitmq` | 51 | 1–1 | 1–1 |
| `lms-staging_readers` | 51 | 2–2 | 2–2 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `lms-authnusers_5` | `http://127.0.0.1:8305/actuator/health/readiness` | 77 | 77 | 100.00 | 122.71 | 321.40 |
| `lms-authnusers_6` | `http://127.0.0.1:8306/actuator/health/readiness` | 77 | 77 | 100.00 | 90.39 | 172.00 |
| `lms-books_1` | `http://127.0.0.1:8301/actuator/health/readiness` | 77 | 77 | 100.00 | 37.99 | 78.00 |
| `lms-books_2` | `http://127.0.0.1:8302/actuator/health/readiness` | 77 | 76 | 98.70 | 81.81 | 119.40 |
| `lms-books_3` | `http://127.0.0.1:8303/actuator/health/readiness` | 77 | 77 | 100.00 | 65.83 | 169.40 |
| `lms-books_4` | `http://127.0.0.1:8304/actuator/health/readiness` | 77 | 77 | 100.00 | 81.03 | 319.20 |
| `lms-lendings_10` | `http://127.0.0.1:8310/actuator/health/readiness` | 77 | 77 | 100.00 | 39.03 | 97.00 |
| `lms-lendings_9` | `http://127.0.0.1:8309/actuator/health/readiness` | 77 | 77 | 100.00 | 40.03 | 97.00 |
| `lms-readers_7` | `http://127.0.0.1:8307/actuator/health/readiness` | 77 | 77 | 100.00 | 29.71 | 85.00 |
| `lms-readers_8` | `http://127.0.0.1:8308/actuator/health/readiness` | 77 | 77 | 100.00 | 26.42 | 78.00 |
