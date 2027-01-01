# Resumo de Execução — `20270101-194019_blue-green-not-ready_r3`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `blue-green-not-ready` (rep. `3`) |
| Ambiente / Orquestrador | `blue-green-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T19:40:19Z` |
| Commit / Branch | `e947b3f1ea8e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1544 | 9.95 | 12.83 | 365.38 | 498.57 | 679.30 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1544`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 155 | 155 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T19:40:54.615Z` | `blue_green_started` | candidate=local dark=green live=blue (0.0.1-SNAPSHOT-5a4deb8) |
| `2027-01-01T19:42:25.976Z` | `dark_not_ready` | slot green (local) did not reach 2 healthy replicas in 90s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsbg-k6` | 70 | 2.85 | 4.25 | 5.19 | 19.15 | 21.42 |
| `lmsbg_authnusers-blue.1.1e1l8qd21f9mmzncp7z4sv1xt` | 72 | 30.56 | 50.92 | 73.74 | 278.13 | 279.10 |
| `lmsbg_authnusers-blue.2.qq3r86z0u72ndsmebk5k28n1k` | 72 | 29.08 | 46.89 | 52.45 | 281.84 | 283.10 |
| `lmsbg_authnusers-green.1.3b6uh801wq6pvj5y2wt9d0f58` | 4 | 98.01 | 101.18 | 101.72 | 81.58 | 111.90 |
| `lmsbg_authnusers-green.1.fxs0u7d2klzvf13zn27ubh6f6` | 4 | 99.04 | 101.46 | 101.80 | 76.11 | 110.50 |
| `lmsbg_authnusers-green.1.ia1s0vecxwalpanf04t3onaet` | 3 | 98.79 | 101.33 | 101.49 | 76.37 | 102.00 |
| `lmsbg_authnusers-green.1.mkz4c6mrle1i70kz6q3qkaonf` | 4 | 100.39 | 104.01 | 104.26 | 80.61 | 115.80 |
| `lmsbg_authnusers-green.1.s575a7lq4ts7456yxxjafhqm7` | 4 | 99.94 | 103.78 | 104.29 | 79.45 | 109.40 |
| `lmsbg_authnusers-green.1.waw3f9crjcffmsz7lqr6mfk9s` | 4 | 99.83 | 102.99 | 103.29 | 79.09 | 112.00 |
| `lmsbg_authnusers-green.1.yzrx7s6s3strebza8yj2dpb7c` | 3 | 97.11 | 98.36 | 98.57 | 71.75 | 96.30 |
| `lmsbg_authnusers-green.2.0yqw5tn292i80wo75415whdx8` | 3 | 97.43 | 101.19 | 101.73 | 74.61 | 102.40 |
| `lmsbg_authnusers-green.2.8tbm1nqeojr1m1uf4hc4bakcw` | 4 | 98.65 | 101.55 | 101.58 | 81.81 | 114.30 |
| `lmsbg_authnusers-green.2.9327xufw1sevr9iju8gcm1rgc` | 3 | 99.01 | 101.77 | 102.20 | 75.01 | 99.33 |
| `lmsbg_authnusers-green.2.amk5fo6t9orkadarwy6fsgd1a` | 3 | 97.33 | 98.20 | 98.34 | 81.94 | 110.00 |
| `lmsbg_authnusers-green.2.cotz9es8r9gj6v1jqlqf1fhmc` | 3 | 101.07 | 107.01 | 107.68 | 73.88 | 99.46 |
| `lmsbg_authnusers-green.2.e18m6blshmqlf6pmvsovydfak` | 3 | 100.46 | 103.90 | 104.41 | 78.00 | 104.50 |
| `lmsbg_authnusers-green.2.vd65wst9hu1gkrrvm9gz98bp2` | 3 | 96.02 | 97.37 | 97.59 | 77.41 | 102.60 |
| `lmsbg_postgres.1.hmp9ltek9gxkvrv23uyywrrpm` | 72 | 3.08 | 12.85 | 24.84 | 71.55 | 72.33 |
| `lmsbg_rabbitmq.1.zi4tifh9rjzip6i94dvkob342` | 72 | 31.28 | 217.02 | 277.30 | 137.43 | 193.10 |
| `lmsbg_traefik.1.1q6kso44pas5au21xa8vgce6d` | 72 | 5.22 | 17.10 | 23.76 | 25.60 | 26.56 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsbg_authnusers-blue` | 72 | 2–2 | 2–2 |
| `lmsbg_authnusers-green` | 72 | 0–0 | 0–2 |
| `lmsbg_postgres` | 72 | 1–1 | 1–1 |
| `lmsbg_rabbitmq` | 72 | 1–1 | 1–1 |
| `lmsbg_traefik` | 72 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8192/ping` | 157 | 157 | 100.00 | 14.15 | 32.00 |
