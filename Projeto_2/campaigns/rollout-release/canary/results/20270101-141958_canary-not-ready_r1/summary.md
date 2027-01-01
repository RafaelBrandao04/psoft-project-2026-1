# Resumo de Execução — `20270101-142029_canary-not-ready_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `canary-not-ready` (rep. `1`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T14:20:29Z` |
| Commit / Branch | `f76d771f2ca6` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1829 | 9.99 | 7.45 | 21.61 | 37.06 | 113.38 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1829`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 184 | 184 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T14:21:03.414Z` | `canary_started` | 2.0.2-2976eaf on green, live 2.0.2-fe3eee9 |
| `2027-01-01T14:23:04.441Z` | `candidate_not_ready` | no exposure: not ready in 120 s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6` | 80 | 2.26 | 3.31 | 4.59 | 21.20 | 22.87 |
| `lmscanary_authnusers.1.shqn30vj2rnrz6zaao1klc4xi` | 81 | 1.90 | 5.74 | 13.96 | 334.71 | 338.60 |
| `lmscanary_books-command-blue.1.sqatbrrlhlefwib9snkcjf26d` | 81 | 3.15 | 6.66 | 22.36 | 387.47 | 395.20 |
| `lmscanary_books-command-blue.2.ym9ryusl3apje44e0x017vhvj` | 81 | 3.27 | 8.80 | 15.48 | 385.57 | 393.70 |
| `lmscanary_books-command-green.1.59z8omz9vm5o32fz5xi7qp9eo` | 6 | 275.15 | 310.48 | 312.53 | 170.90 | 240.00 |
| `lmscanary_books-command-green.1.6vxeublx2bmg2mq2wivv57ol8` | 4 | 281.99 | 356.41 | 370.61 | 176.85 | 242.70 |
| `lmscanary_books-command-green.1.d0idy9fjnhsjje6a0vk1fatwp` | 4 | 289.95 | 367.25 | 379.27 | 164.13 | 239.40 |
| `lmscanary_books-command-green.1.i1xbz66zylvqzmd1x6u8n715w` | 4 | 266.71 | 401.90 | 411.06 | 186.20 | 230.00 |
| `lmscanary_books-command-green.1.j87giahq2bfixwty9c3it8hp5` | 4 | 241.95 | 367.56 | 384.69 | 175.82 | 227.10 |
| `lmscanary_books-command-green.1.mpgr89fndt1c7wyuqrmm2t36z` | 4 | 252.35 | 358.98 | 372.46 | 176.28 | 236.40 |
| `lmscanary_books-command-green.1.p17jtc7542p84mvmutbt0c6xl` | 4 | 304.40 | 356.07 | 358.56 | 167.80 | 244.30 |
| `lmscanary_books-command-green.1.x58dvunipbxjwj4g2r40tysn5` | 4 | 278.28 | 317.11 | 319.17 | 161.35 | 233.20 |
| `lmscanary_books-command-green.2.0rplqhnjc8knfxg815qluerr8` | 3 | 349.02 | 382.83 | 388.44 | 186.57 | 240.40 |
| `lmscanary_books-command-green.2.g43j34jcyuzsqb22x0wl07rzi` | 2 | 242.84 | 264.59 | 267.01 | 118.68 | 163.40 |
| `lmscanary_books-command-green.2.j73908movvj2xqr5ra0xffyko` | 6 | 245.14 | 326.86 | 330.14 | 163.49 | 218.50 |
| `lmscanary_books-command-green.2.m5w4g9gbz5pmgemvvw8ljohfc` | 3 | 312.93 | 400.57 | 411.09 | 157.30 | 224.20 |
| `lmscanary_books-command-green.2.pox3rflz92s945x72aa0ipsl5` | 4 | 249.31 | 391.64 | 410.03 | 183.29 | 239.80 |
| `lmscanary_books-command-green.2.qswoooo3m9zpgnqi8e8rivg3w` | 4 | 242.37 | 392.78 | 413.62 | 184.99 | 243.40 |
| `lmscanary_books-command-green.2.rt7i8oqkctgqndg8estpb43he` | 4 | 288.20 | 415.03 | 430.12 | 187.28 | 228.40 |
| `lmscanary_books-command-green.2.y8fzdh2p5s8sr2radfxrkkwfw` | 4 | 274.56 | 391.39 | 404.90 | 184.35 | 227.90 |
| `lmscanary_books-command-green.2.z9etlfrinscc0lcgz0uqsl37l` | 3 | 328.35 | 397.23 | 406.90 | 170.46 | 235.30 |
| `lmscanary_books-query-blue.1.qg509ix0onjbtpvtutb2uexbe` | 81 | 4.95 | 11.24 | 26.67 | 304.69 | 308.70 |
| `lmscanary_books-query-blue.2.zkblzcubiird1bwt5t4jjr2bt` | 81 | 4.96 | 12.32 | 31.60 | 310.03 | 313.50 |
| `lmscanary_books-query-green.1.ibvz9ojpbx75imrs9ugn7w1x1` | 51 | 45.56 | 330.98 | 396.07 | 257.93 | 288.90 |
| `lmscanary_books-query-green.2.o1daatqcpsxc6t9x1cobaglh2` | 51 | 42.63 | 311.11 | 371.51 | 261.59 | 282.20 |
| `lmscanary_mongo.1.nujcra0o3wjcssf6w5c9p086g` | 81 | 11.51 | 53.13 | 82.97 | 89.74 | 192.40 |
| `lmscanary_postgres.1.ddt5b82cayefqe20v5zi12gvi` | 81 | 2.53 | 10.50 | 12.22 | 97.73 | 99.22 |
| `lmscanary_rabbitmq.1.w9etmtdejhfif2wb6kuhkzwpx` | 81 | 29.79 | 255.31 | 304.88 | 149.33 | 209.80 |
| `lmscanary_traefik.1.utdl5vc7kl32l060zg7di91rw` | 81 | 3.96 | 11.06 | 18.13 | 29.51 | 44.98 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 81 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 81 | 2–2 | 2–2 |
| `lmscanary_books-command-green` | 81 | 0–0 | 0–2 |
| `lmscanary_books-query-blue` | 81 | 2–2 | 2–2 |
| `lmscanary_books-query-green` | 81 | 0–2 | 0–2 |
| `lmscanary_mongo` | 81 | 1–1 | 1–1 |
| `lmscanary_postgres` | 81 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 81 | 1–1 | 1–1 |
| `lmscanary_traefik` | 81 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 184 | 184 | 100.00 | 8.95 | 24.42 |
