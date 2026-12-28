# Resumo de Execução — `20261228-191840_mongo-empty_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `mongo-empty` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T19:18:40Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1275 | 11.98 | 12.81 | 3008.75 | 3011.01 | 3027.13 | 37.569 | 73.647 | 62.43 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=796`, `4xx=143`, `5xx=336`, `transporte/timeout=0`.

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
| `2026-12-28T19:19:47.570Z` | `fault_injected` | MongoDB killed and kept down for 40 s, data volume deleted |
| `2026-12-28T19:20:27.500Z` | `dependency_returning` | mongo started again (1 replica(s)) |
| `2026-12-28T19:20:31.642Z` | `dependency_back` | mongo healthy |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 49 | 2.38 | 4.03 | 4.44 | 35.63 | 40.44 |
| `lmsavail_authnusers.1.n739528yy5pxcuocieyg3tfki` | 51 | 8.64 | 17.73 | 31.24 | 260.15 | 262.30 |
| `lmsavail_authnusers.2.wcp926nynat6f5xiqgu8aqpe5` | 51 | 8.00 | 16.98 | 17.93 | 313.85 | 316.20 |
| `lmsavail_books-command.1.zbyt7259k88ck6fsmjqiuzciu` | 51 | 25.37 | 100.59 | 103.76 | 305.18 | 315.70 |
| `lmsavail_books-command.2.vgyfihcfabo7xnckrd8fq343b` | 51 | 24.98 | 98.29 | 101.12 | 304.58 | 314.70 |
| `lmsavail_books-query.1.8i40u3gcz7qzegkp4571qtm4u` | 51 | 4.77 | 10.03 | 25.62 | 230.86 | 238.50 |
| `lmsavail_books-query.2.r9eyr40xtwtdf8zzg6iczg4pp` | 51 | 4.68 | 8.52 | 19.78 | 228.88 | 234.60 |
| `lmsavail_mongo.1.a0ht7mi4lsio9ndn9pgidbh0e` | 17 | 2.62 | 7.94 | 16.12 | 95.70 | 97.39 |
| `lmsavail_mongo.1.phhyyiuauocmfjnq53fdb5f4d` | 15 | 2.05 | 5.09 | 5.13 | 93.57 | 97.99 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 51 | 4.76 | 13.52 | 16.89 | 154.45 | 158.70 |
| `lmsavail_rabbitmq.1.75uw82k8x8z9y3h3wqnlw938f` | 51 | 6.94 | 4.60 | 254.24 | 138.84 | 143.40 |
| `lmsavail_readers.1.iib1n7l56v6o39vpgbj7xi9oj` | 51 | 2.80 | 6.62 | 8.36 | 310.83 | 316.00 |
| `lmsavail_readers.2.wr8sk5eaef2sro80j3ttwpa6x` | 51 | 3.35 | 6.35 | 22.34 | 263.57 | 266.10 |
| `lmsavail_traefik.1.cg6rgy6gt16w0lnpwble3cqct` | 51 | 4.34 | 10.07 | 10.85 | 37.87 | 41.55 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 51 | 2–2 | 2–2 |
| `lmsavail_books-command` | 51 | 2–2 | 2–2 |
| `lmsavail_books-query` | 51 | 2–2 | 2–2 |
| `lmsavail_mongo` | 51 | 0–1 | 0–1 |
| `lmsavail_postgres` | 51 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 51 | 1–1 | 1–1 |
| `lmsavail_readers` | 51 | 2–2 | 2–2 |
| `lmsavail_traefik` | 51 | 1–1 | 1–1 |
