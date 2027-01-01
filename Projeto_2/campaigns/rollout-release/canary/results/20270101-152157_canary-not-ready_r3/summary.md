# Resumo de Execução — `20270101-152229_canary-not-ready_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `canary-not-ready` (rep. `3`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T15:22:29Z` |
| Commit / Branch | `f76d771f2ca6` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1857 | 9.99 | 7.33 | 22.89 | 38.30 | 84.64 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1857`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 187 | 187 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T15:23:02.039Z` | `canary_started` | 2.0.2-2976eaf on green, live 2.0.2-fe3eee9 |
| `2027-01-01T15:25:05.532Z` | `candidate_not_ready` | no exposure: not ready in 120 s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6` | 82 | 2.39 | 3.17 | 5.66 | 21.13 | 22.85 |
| `lmscanary_authnusers.1.8wox3v9mf2mrwul79roh0hdjn` | 83 | 2.70 | 7.91 | 59.08 | 338.85 | 344.90 |
| `lmscanary_books-command-blue.1.l2by1ne640ng261dib37v69xg` | 83 | 3.71 | 9.65 | 14.69 | 398.18 | 404.00 |
| `lmscanary_books-command-blue.2.yiydu7r7t2oof4xd4nq254rmc` | 83 | 3.48 | 7.87 | 10.88 | 390.08 | 393.00 |
| `lmscanary_books-command-green.1.0shc2qbahu1y8n8j2uoig39c6` | 3 | 315.34 | 390.87 | 401.92 | 169.69 | 235.10 |
| `lmscanary_books-command-green.1.7zlxvkpmw5iw6cx9mk1hsukat` | 4 | 335.04 | 385.36 | 388.10 | 129.60 | 196.60 |
| `lmscanary_books-command-green.1.g8j1b4yts58gxq1tj0m2itum7` | 4 | 231.86 | 379.62 | 400.49 | 178.69 | 245.10 |
| `lmscanary_books-command-green.1.hxwxb2s6ys2og56w6i1ndvo3s` | 4 | 264.15 | 323.24 | 335.98 | 162.77 | 230.90 |
| `lmscanary_books-command-green.1.no481cs4d5p2zp7ixyewi1jq2` | 4 | 265.76 | 389.79 | 400.59 | 189.18 | 236.50 |
| `lmscanary_books-command-green.1.nq4s6qdxzhxvoejdtczbwuv2a` | 6 | 241.57 | 287.89 | 290.62 | 168.80 | 216.40 |
| `lmscanary_books-command-green.1.wgcrsxiqczwmvd1ftfttzq4ut` | 4 | 288.23 | 398.60 | 406.54 | 191.18 | 230.90 |
| `lmscanary_books-command-green.1.wgnznhf886kr4eioorv1yyl5a` | 3 | 311.24 | 396.58 | 406.95 | 162.03 | 226.90 |
| `lmscanary_books-command-green.1.zbbyx6bchhr3xk9xwtpqp9vcb` | 4 | 270.52 | 396.32 | 411.19 | 186.62 | 233.00 |
| `lmscanary_books-command-green.2.3ck0vfqlr7uyoaey9y5fwghzc` | 4 | 271.40 | 380.59 | 394.62 | 188.68 | 239.50 |
| `lmscanary_books-command-green.2.bgpu6zvs4l921dgjnpibfzoee` | 3 | 348.91 | 398.88 | 405.03 | 174.57 | 221.70 |
| `lmscanary_books-command-green.2.i3picuw47cfgzrb7l7gkd4kcq` | 4 | 300.00 | 390.48 | 402.03 | 184.28 | 229.50 |
| `lmscanary_books-command-green.2.jom54fndph6ob91iyjzjcod4o` | 3 | 340.86 | 398.00 | 404.69 | 175.93 | 224.60 |
| `lmscanary_books-command-green.2.paedh7hylkgbwbpkjhyyf5yoo` | 4 | 271.19 | 381.50 | 401.39 | 180.93 | 231.60 |
| `lmscanary_books-command-green.2.pv221ursl5az9hogbsn946fuw` | 4 | 332.17 | 380.39 | 382.49 | 122.33 | 204.50 |
| `lmscanary_books-command-green.2.px4krvwuoaxj04oafdtxnestt` | 4 | 284.51 | 393.45 | 406.61 | 187.47 | 235.80 |
| `lmscanary_books-command-green.2.sw5b1pghogq1rqjuo97vydy3y` | 6 | 263.33 | 341.73 | 358.68 | 171.15 | 228.90 |
| `lmscanary_books-command-green.2.uzsqvzqd8fa1ftojpqsl2m2in` | 4 | 259.09 | 287.18 | 289.60 | 157.69 | 225.60 |
| `lmscanary_books-query-blue.1.il5hw9gyhvgpyaer7n0im0ynw` | 83 | 5.05 | 10.90 | 33.36 | 308.36 | 310.50 |
| `lmscanary_books-query-blue.2.5xaqd7zwxu6n4nofajd1qwqjz` | 83 | 5.04 | 15.02 | 30.89 | 305.46 | 307.70 |
| `lmscanary_books-query-green.1.7oxfekrhn4ont3yzwp89v35zv` | 54 | 43.56 | 313.25 | 384.88 | 263.06 | 287.20 |
| `lmscanary_books-query-green.2.v3xn2xn2wze8cld4y986ue1xr` | 54 | 45.43 | 353.97 | 384.54 | 264.36 | 291.00 |
| `lmscanary_mongo.1.r6tyc837z7unyhe18n23hn4xc` | 83 | 12.48 | 49.59 | 64.31 | 88.62 | 196.20 |
| `lmscanary_postgres.1.439mkjy7xd9wntcldg10gthd9` | 83 | 2.28 | 7.30 | 13.65 | 98.68 | 102.70 |
| `lmscanary_rabbitmq.1.kw4cpu397ddbhwb60y2m7q641` | 83 | 34.49 | 245.68 | 325.27 | 144.26 | 206.40 |
| `lmscanary_traefik.1.387wu5kfn4og3983fj28rcbn9` | 83 | 4.07 | 10.58 | 23.11 | 28.96 | 39.39 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 83 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 83 | 2–2 | 2–2 |
| `lmscanary_books-command-green` | 83 | 0–0 | 0–2 |
| `lmscanary_books-query-blue` | 83 | 2–2 | 2–2 |
| `lmscanary_books-query-green` | 83 | 0–2 | 0–2 |
| `lmscanary_mongo` | 83 | 1–1 | 1–1 |
| `lmscanary_postgres` | 83 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 83 | 1–1 | 1–1 |
| `lmscanary_traefik` | 83 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 187 | 187 | 100.00 | 10.33 | 24.83 |
