# Resumo de Execução — `20261228-210306_gateway-kill_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `gateway-kill` (rep. `2`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T21:03:06Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 776 | 11.64 | 5.87 | 122.37 | 144.06 | 223.08 | 10.954 | 89.046 | 89.05 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=691`, `4xx=0`, `5xx=0`, `transporte/timeout=85`.

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 22 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 67 | 48 | 71.642 | 10 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 0.0 | primeira falha observada |
| TTR | 19.2 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T21:04:14.839Z` | `fault_injected` | docker kill of the only Traefik instance |
| `2026-12-28T21:04:19.174Z` | `redundancy_restored` | Traefik back with every replica UP |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 31 | 2.51 | 4.36 | 5.14 | 35.71 | 41.88 |
| `lmsavail_authnusers.1.wpik6e7453rwkx4madjcu1tgu` | 32 | 5.02 | 14.54 | 16.84 | 267.18 | 268.40 |
| `lmsavail_authnusers.2.ox6gk5751fke356ax0p8uxuru` | 32 | 8.99 | 15.82 | 16.76 | 290.37 | 291.70 |
| `lmsavail_books-command.1.3l6aume46vveoh7l7zi0wnisd` | 32 | 2.04 | 6.47 | 7.28 | 312.20 | 313.80 |
| `lmsavail_books-command.2.vg4pjxzdnslzzcmhakyloitv3` | 32 | 2.61 | 6.17 | 7.25 | 305.88 | 307.90 |
| `lmsavail_books-query.1.6xo9yvh4get8saj79a7olcxfb` | 32 | 2.85 | 5.87 | 6.87 | 229.83 | 231.30 |
| `lmsavail_books-query.2.m6m1hkd3rsdamn3dcj12mikuu` | 32 | 3.22 | 6.45 | 8.99 | 229.95 | 234.90 |
| `lmsavail_mongo.1.n5rqwihq4kr8pnjmrri5fge2y` | 32 | 2.91 | 5.16 | 6.42 | 107.67 | 108.50 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 32 | 2.23 | 7.54 | 7.84 | 237.74 | 238.40 |
| `lmsavail_rabbitmq.1.k3gjuk0cft0jot3jmrraff8yw` | 32 | 12.23 | 6.10 | 269.22 | 162.38 | 164.00 |
| `lmsavail_readers.1.wr6vqsd5466clk7lsbqr4507q` | 32 | 2.40 | 6.17 | 7.74 | 275.75 | 281.80 |
| `lmsavail_readers.2.ii81frlfj4t8t3vf60zt14nlr` | 32 | 2.45 | 5.72 | 6.37 | 275.36 | 281.10 |
| `lmsavail_traefik.1.jzyaucwn3n8tafs3d0g99op7z` | 15 | 4.32 | 9.66 | 9.90 | 32.68 | 33.31 |
| `lmsavail_traefik.1.nb7b10j5yswx901gdh034261q` | 16 | 6.18 | 14.98 | 19.92 | 25.99 | 39.48 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsavail_authnusers` | 32 | 2–2 | 2–2 |
| `lmsavail_books-command` | 32 | 2–2 | 2–2 |
| `lmsavail_books-query` | 32 | 2–2 | 2–2 |
| `lmsavail_mongo` | 32 | 1–1 | 1–1 |
| `lmsavail_postgres` | 32 | 1–1 | 1–1 |
| `lmsavail_rabbitmq` | 32 | 1–1 | 1–1 |
| `lmsavail_readers` | 32 | 2–2 | 2–2 |
| `lmsavail_traefik` | 32 | 0–1 | 1–1 |
