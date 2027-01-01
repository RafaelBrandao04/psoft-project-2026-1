# Resumo de Execução — `20270101-145135_canary-not-ready_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `canary-not-ready` (rep. `2`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T14:51:35Z` |
| Commit / Branch | `f76d771f2ca6` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1857 | 9.99 | 7.33 | 22.17 | 35.46 | 78.31 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1857`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 187 | 187 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T14:52:08.268Z` | `canary_started` | 2.0.2-2976eaf on green, live 2.0.2-fe3eee9 |
| `2027-01-01T14:54:11.750Z` | `candidate_not_ready` | no exposure: not ready in 120 s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6` | 83 | 2.47 | 3.44 | 5.48 | 21.38 | 23.84 |
| `lmscanary_authnusers.1.pnjoxvh9gadc090iwgcofgc43` | 84 | 2.06 | 6.50 | 22.84 | 336.72 | 339.20 |
| `lmscanary_books-command-blue.1.4c2xlk9yw2g25tfeadpzgien3` | 84 | 3.72 | 10.91 | 21.24 | 402.94 | 406.70 |
| `lmscanary_books-command-blue.2.ww48nnu73tsliev7uh1j7g5tc` | 84 | 3.50 | 9.68 | 21.75 | 387.22 | 394.50 |
| `lmscanary_books-command-green.1.28hygpqmuup6kxa8kwpw4wrhq` | 3 | 300.58 | 396.28 | 408.95 | 154.88 | 222.20 |
| `lmscanary_books-command-green.1.5iqb6xn3tqrrixtw0r3gq0yon` | 4 | 316.33 | 359.98 | 363.92 | 179.17 | 237.70 |
| `lmscanary_books-command-green.1.5xxm9rewwc09e062h1tn0l476` | 4 | 285.21 | 340.56 | 340.61 | 159.41 | 232.10 |
| `lmscanary_books-command-green.1.6zt92lr85ta5i6sk10urd48vb` | 4 | 272.24 | 392.79 | 403.99 | 187.50 | 235.10 |
| `lmscanary_books-command-green.1.k2lyb4ua0ul7jamfthhnordyk` | 6 | 255.76 | 298.00 | 300.10 | 173.48 | 214.00 |
| `lmscanary_books-command-green.1.lp1gv44z52t8wnei1e1f2zfxb` | 4 | 262.63 | 388.74 | 405.42 | 182.05 | 232.30 |
| `lmscanary_books-command-green.1.pkp54qatyfvb4thyxvvkpj2us` | 4 | 322.11 | 399.24 | 414.19 | 190.53 | 230.80 |
| `lmscanary_books-command-green.1.r6rpz4teiiweq08u59mujf3z7` | 3 | 312.55 | 335.75 | 337.87 | 157.30 | 196.30 |
| `lmscanary_books-command-green.1.xydj521d7vc0r1y4din921k69` | 4 | 254.84 | 332.29 | 344.35 | 169.78 | 235.40 |
| `lmscanary_books-command-green.2.2rijb3qxkrbj59h33f8pf27q1` | 3 | 349.49 | 399.81 | 404.57 | 179.10 | 234.80 |
| `lmscanary_books-command-green.2.86pfjp8pnog99e8vw4w14jjik` | 6 | 255.14 | 316.47 | 328.37 | 177.78 | 215.00 |
| `lmscanary_books-command-green.2.kei32j9skhorqhmfjf9wj67cf` | 3 | 348.60 | 402.36 | 411.80 | 188.90 | 240.20 |
| `lmscanary_books-command-green.2.kkbds48dz4quzsy1y7rh3axwn` | 4 | 277.88 | 404.55 | 412.48 | 194.88 | 237.60 |
| `lmscanary_books-command-green.2.o9zbm4idr2yapmdt79czzq6rf` | 4 | 289.10 | 339.62 | 341.83 | 166.16 | 233.70 |
| `lmscanary_books-command-green.2.pozk1euyd9thklfnrfgb3hnfp` | 4 | 295.34 | 401.22 | 413.37 | 186.53 | 230.30 |
| `lmscanary_books-command-green.2.rowx4ndshdb1vcwlpij30ylqm` | 3 | 313.68 | 393.76 | 404.09 | 161.04 | 224.50 |
| `lmscanary_books-command-green.2.sc2oo2n7eop3atmg4hpupva9x` | 4 | 261.81 | 389.43 | 404.64 | 183.05 | 231.20 |
| `lmscanary_books-command-green.2.tqzh75hlttwxvmaxl6wulsuz5` | 4 | 248.60 | 382.13 | 405.28 | 172.48 | 229.70 |
| `lmscanary_books-query-blue.1.d7v5lv9smt6bbzj2eh1dwp1jg` | 84 | 5.79 | 11.18 | 88.54 | 313.88 | 329.10 |
| `lmscanary_books-query-blue.2.bctykvqamx2xdaegqe2m06q8v` | 84 | 6.54 | 19.64 | 92.41 | 305.36 | 324.40 |
| `lmscanary_books-query-green.1.8wj79nyhounaptwyg02s3hirn` | 54 | 46.48 | 331.06 | 399.46 | 264.39 | 290.10 |
| `lmscanary_books-query-green.2.vkpbpn2aad2e4wrsjijvdioh1` | 54 | 46.33 | 350.99 | 402.02 | 261.74 | 278.30 |
| `lmscanary_mongo.1.1tvj2a5x5dm0f1x0zh31f4tsz` | 84 | 12.70 | 58.58 | 96.28 | 88.03 | 198.10 |
| `lmscanary_postgres.1.2to6fkfv93ht9y1ib05mjhgvk` | 84 | 2.14 | 9.39 | 12.68 | 97.80 | 99.17 |
| `lmscanary_rabbitmq.1.lqi4dkdw0h8tusl9z7rwycszg` | 84 | 32.20 | 263.72 | 327.96 | 153.40 | 213.70 |
| `lmscanary_traefik.1.apttnedxw86hl5fjex1sugnbf` | 84 | 3.98 | 12.04 | 21.13 | 28.96 | 41.37 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 84 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 84 | 2–2 | 2–2 |
| `lmscanary_books-command-green` | 84 | 0–0 | 0–2 |
| `lmscanary_books-query-blue` | 84 | 2–2 | 2–2 |
| `lmscanary_books-query-green` | 84 | 0–2 | 0–2 |
| `lmscanary_mongo` | 84 | 1–1 | 1–1 |
| `lmscanary_postgres` | 84 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 84 | 1–1 | 1–1 |
| `lmscanary_traefik` | 84 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 187 | 187 | 100.00 | 9.30 | 25.48 |
