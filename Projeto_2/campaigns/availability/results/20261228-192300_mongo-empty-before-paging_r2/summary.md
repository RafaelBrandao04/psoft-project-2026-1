# Resumo de Execução — `20261228-192301_mongo-empty_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `mongo-empty` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T19:23:01Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1278 | 11.98 | 11.31 | 3007.60 | 3010.01 | 3031.23 | 37.793 | 73.552 | 62.21 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=795`, `4xx=145`, `5xx=338`, `transporte/timeout=0`.

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 107 | 64 | 59.813 | 43 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 2.4 | primeira falha observada |
| TTR | 45.4 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T19:24:09.593Z` | `fault_injected` | MongoDB killed and kept down for 40 s, data volume deleted |
| `2026-12-28T19:24:49.536Z` | `dependency_returning` | mongo started again (1 replica(s)) |
| `2026-12-28T19:24:53.740Z` | `dependency_back` | mongo healthy |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 49 | 2.30 | 4.14 | 4.88 | 43.72 | 49.12 |
| `lmsavail_authnusers.1.n739528yy5pxcuocieyg3tfki` | 50 | 7.99 | 15.96 | 17.19 | 265.32 | 272.20 |
| `lmsavail_authnusers.2.wcp926nynat6f5xiqgu8aqpe5` | 50 | 7.80 | 15.74 | 20.48 | 315.19 | 321.10 |
| `lmsavail_books-command.1.zbyt7259k88ck6fsmjqiuzciu` | 50 | 23.02 | 98.03 | 100.00 | 318.11 | 323.10 |
| `lmsavail_books-command.2.vgyfihcfabo7xnckrd8fq343b` | 50 | 23.11 | 98.03 | 101.53 | 317.63 | 321.10 |
| `lmsavail_books-query.1.8i40u3gcz7qzegkp4571qtm4u` | 50 | 3.05 | 6.25 | 6.79 | 237.03 | 238.70 |
| `lmsavail_books-query.2.r9eyr40xtwtdf8zzg6iczg4pp` | 50 | 3.24 | 6.27 | 7.13 | 235.56 | 239.50 |
| `lmsavail_mongo.1.a0ht7mi4lsio9ndn9pgidbh0e` | 14 | 4.10 | 5.57 | 6.05 | 103.16 | 104.10 |
| `lmsavail_mongo.1.wlh1ff8e9fncoh3sb5v9pl6hb` | 16 | 3.56 | 5.28 | 5.37 | 89.60 | 94.61 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 50 | 4.25 | 11.04 | 17.46 | 182.87 | 185.00 |
| `lmsavail_rabbitmq.1.75uw82k8x8z9y3h3wqnlw938f` | 50 | 3.53 | 5.65 | 53.86 | 139.91 | 144.00 |
| `lmsavail_readers.1.iib1n7l56v6o39vpgbj7xi9oj` | 50 | 2.37 | 5.87 | 8.68 | 313.59 | 319.60 |
| `lmsavail_readers.2.wr8sk5eaef2sro80j3ttwpa6x` | 50 | 2.82 | 5.78 | 22.67 | 268.69 | 275.10 |
| `lmsavail_traefik.1.cg6rgy6gt16w0lnpwble3cqct` | 50 | 4.39 | 11.11 | 15.87 | 48.42 | 51.79 |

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
