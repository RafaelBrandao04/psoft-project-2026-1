# Resumo de Execução — `20261228-190310_mongo-down_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `mongo-down` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T19:03:10Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1271 | 11.97 | 9.75 | 3007.33 | 3009.21 | 3024.68 | 26.672 | 73.328 | 73.33 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=932`, `4xx=0`, `5xx=339`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 107 | 64 | 59.813 | 43 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.8 | primeira falha observada |
| TTR | 45.8 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T19:04:17.173Z` | `fault_injected` | MongoDB killed and kept down for 40 s |
| `2026-12-28T19:04:57.108Z` | `dependency_returning` | mongo started again (1 replica(s)) |
| `2026-12-28T19:05:00.997Z` | `dependency_back` | mongo healthy |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 49 | 2.31 | 4.32 | 4.83 | 44.62 | 51.48 |
| `lmsavail_authnusers.1.j3qbhn9rryra040j1ksh09hhw` | 50 | 8.35 | 16.29 | 40.63 | 261.71 | 263.80 |
| `lmsavail_authnusers.2.ip16sfj10b41uyi7ucsje6z49` | 50 | 8.66 | 19.84 | 20.80 | 267.00 | 268.70 |
| `lmsavail_books-command.1.mdsnzzklus33wlqxwrrzdmpg9` | 50 | 20.50 | 96.20 | 100.67 | 316.97 | 318.90 |
| `lmsavail_books-command.2.pmadssw89nstvzvgkldtqskko` | 50 | 26.41 | 96.74 | 99.87 | 314.44 | 318.80 |
| `lmsavail_books-query.1.q4u0p6w54o588u5fqymy8ojot` | 50 | 3.48 | 7.56 | 10.63 | 237.24 | 239.40 |
| `lmsavail_books-query.2.t8wvnxd2zp75oo36x108g80gr` | 50 | 2.81 | 5.91 | 6.27 | 235.22 | 236.90 |
| `lmsavail_mongo.1.euyeekhjzfc8tpoa2zcz32yr8` | 15 | 1.76 | 4.77 | 5.53 | 90.63 | 91.20 |
| `lmsavail_mongo.1.vwjimdjwx4ec9np3lv3rj0trs` | 16 | 8.97 | 29.05 | 98.98 | 212.93 | 215.90 |
| `lmsavail_postgres.1.35tr90082mjbqxiyqikcsc65h` | 50 | 4.85 | 11.86 | 18.26 | 178.99 | 183.50 |
| `lmsavail_rabbitmq.1.75uw82k8x8z9y3h3wqnlw938f` | 50 | 8.19 | 5.80 | 266.56 | 148.67 | 154.70 |
| `lmsavail_readers.1.d42q7839oi4bvit57gerf1tp4` | 50 | 1.57 | 4.66 | 5.63 | 278.76 | 279.60 |
| `lmsavail_readers.2.51pkk9prf5ssudjiaa3s27kvy` | 50 | 1.87 | 5.06 | 5.34 | 307.79 | 308.90 |
| `lmsavail_traefik.1.lhuqc8sh139qur0p8ytq1cd9k` | 50 | 4.95 | 11.32 | 16.25 | 50.16 | 64.86 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 50 | 2–2 | 2–2 |
| `lmsavail_books-command` | 50 | 2–2 | 2–2 |
| `lmsavail_books-query` | 50 | 2–2 | 2–2 |
| `lmsavail_mongo` | 50 | 0–1 | 0–1 |
| `lmsavail_postgres` | 50 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 50 | 1–1 | 1–1 |
| `lmsavail_readers` | 50 | 2–2 | 2–2 |
| `lmsavail_traefik` | 50 | 1–1 | 1–1 |
