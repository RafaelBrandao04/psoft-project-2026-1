# Resumo de Execução — `20261228-210054_gateway-kill_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `gateway-kill` (rep. `1`) |
| Ambiente / Orquestrador | `avail-swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T21:00:54Z` |
| Commit / Branch | `c0c29b8edfd9` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.9-pre-freeze` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 777 | 11.65 | 7.28 | 124.28 | 143.98 | 290.98 | 10.811 | 89.189 | 89.19 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=693`, `4xx=0`, `5xx=0`, `transporte/timeout=84`.

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 21 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 68 | 49 | 72.059 | 10 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 0.0 | primeira falha observada |
| TTR | 19.3 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T21:02:02.735Z` | `fault_injected` | docker kill of the only Traefik instance |
| `2026-12-28T21:02:07.117Z` | `redundancy_restored` | Traefik back with every replica UP |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsavail-k6` | 31 | 2.92 | 3.51 | 19.20 | 34.88 | 46.09 |
| `lmsavail_authnusers.1.wpik6e7453rwkx4madjcu1tgu` | 32 | 8.83 | 17.65 | 18.87 | 264.81 | 266.20 |
| `lmsavail_authnusers.2.ox6gk5751fke356ax0p8uxuru` | 32 | 5.68 | 16.35 | 17.14 | 287.98 | 293.20 |
| `lmsavail_books-command.1.3l6aume46vveoh7l7zi0wnisd` | 32 | 2.48 | 6.54 | 8.77 | 309.40 | 310.90 |
| `lmsavail_books-command.2.vg4pjxzdnslzzcmhakyloitv3` | 32 | 3.10 | 5.98 | 6.58 | 302.65 | 305.00 |
| `lmsavail_books-query.1.6xo9yvh4get8saj79a7olcxfb` | 32 | 4.55 | 8.07 | 14.34 | 227.16 | 233.50 |
| `lmsavail_books-query.2.m6m1hkd3rsdamn3dcj12mikuu` | 32 | 4.65 | 8.86 | 11.70 | 226.82 | 228.50 |
| `lmsavail_mongo.1.n5rqwihq4kr8pnjmrri5fge2y` | 32 | 3.42 | 6.52 | 35.66 | 107.47 | 112.60 |
| `lmsavail_postgres.1.wgrcieifmjf8qcr0kezh7ugea` | 32 | 2.20 | 7.79 | 9.77 | 237.05 | 238.10 |
| `lmsavail_rabbitmq.1.k3gjuk0cft0jot3jmrraff8yw` | 32 | 9.99 | 4.99 | 273.36 | 166.03 | 232.20 |
| `lmsavail_readers.1.wr6vqsd5466clk7lsbqr4507q` | 32 | 2.47 | 6.41 | 6.51 | 272.35 | 278.00 |
| `lmsavail_readers.2.ii81frlfj4t8t3vf60zt14nlr` | 32 | 2.74 | 6.40 | 6.87 | 272.26 | 277.80 |
| `lmsavail_traefik.1.jzyaucwn3n8tafs3d0g99op7z` | 16 | 6.51 | 18.78 | 19.79 | 26.80 | 32.61 |
| `lmsavail_traefik.1.v1w0wq56zs6luy7a9b3cg7yvu` | 15 | 4.66 | 8.90 | 9.04 | 60.87 | 62.07 |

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
