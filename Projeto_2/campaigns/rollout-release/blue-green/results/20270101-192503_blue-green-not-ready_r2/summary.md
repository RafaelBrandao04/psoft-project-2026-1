# Resumo de Execução — `20270101-192538_blue-green-not-ready_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `blue-green-not-ready` (rep. `2`) |
| Ambiente / Orquestrador | `blue-green-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T19:25:38Z` |
| Commit / Branch | `e947b3f1ea8e` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1549 | 9.95 | 12.54 | 362.14 | 544.28 | 839.05 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1549`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 156 | 156 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T19:26:12.560Z` | `blue_green_started` | candidate=local dark=green live=blue (0.0.1-SNAPSHOT-5a4deb8) |
| `2027-01-01T19:27:44.435Z` | `dark_not_ready` | slot green (local) did not reach 2 healthy replicas in 90s |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsbg-k6` | 74 | 3.00 | 5.14 | 7.49 | 19.31 | 21.12 |
| `lmsbg_authnusers-blue.1.yp1ucng2glynfyyatp7kybywf` | 74 | 28.97 | 46.74 | 62.25 | 280.41 | 281.40 |
| `lmsbg_authnusers-blue.2.8tq37z4acd2cr35jtvssgzyi0` | 74 | 32.30 | 53.80 | 62.13 | 281.43 | 282.80 |
| `lmsbg_authnusers-green.1.1kc8stec6eowwdkouvkkwfe4k` | 3 | 98.69 | 100.96 | 101.27 | 65.62 | 90.58 |
| `lmsbg_authnusers-green.1.1n3lw3xbudz5hx9492dsxqb46` | 4 | 99.80 | 101.62 | 101.66 | 71.93 | 105.00 |
| `lmsbg_authnusers-green.1.fbu8wvf4qbyo5kuidjyviaqrk` | 4 | 98.70 | 100.79 | 101.09 | 79.31 | 114.70 |
| `lmsbg_authnusers-green.1.h4yspv99ckq854tbgmrs5hxaf` | 4 | 98.95 | 103.16 | 103.61 | 78.33 | 113.60 |
| `lmsbg_authnusers-green.1.mwf5iv05aabs4sy3snh9bfyqv` | 3 | 95.13 | 95.42 | 95.43 | 79.03 | 106.00 |
| `lmsbg_authnusers-green.1.nwfcffxbxsogml63acdzglq5j` | 5 | 79.79 | 103.47 | 104.18 | 64.22 | 115.10 |
| `lmsbg_authnusers-green.1.w7ceklo7bcwuboy7sug6akgic` | 4 | 98.00 | 99.82 | 100.05 | 83.16 | 114.40 |
| `lmsbg_authnusers-green.2.fpuhfflcmggqnjj06joz3becb` | 4 | 100.38 | 101.57 | 101.60 | 74.46 | 105.70 |
| `lmsbg_authnusers-green.2.gggalahbwg3qinqo2fotuo1rf` | 4 | 98.95 | 102.72 | 102.87 | 79.56 | 115.40 |
| `lmsbg_authnusers-green.2.hodidk8zwjpsl04hre3rk8ne3` | 4 | 99.25 | 103.03 | 103.49 | 77.83 | 113.50 |
| `lmsbg_authnusers-green.2.kl0vysmi8octqmrkg71lae0d8` | 3 | 95.34 | 96.31 | 96.40 | 82.82 | 111.20 |
| `lmsbg_authnusers-green.2.nn46ndje0wt718kvpz1m266n9` | 3 | 99.29 | 104.71 | 105.36 | 70.46 | 91.50 |
| `lmsbg_authnusers-green.2.sbiymucmd1oks9xqbf38zyama` | 3 | 98.57 | 100.02 | 100.23 | 65.75 | 91.31 |
| `lmsbg_authnusers-green.2.uvn8y0vvhl2d0lkbzcz7an984` | 4 | 96.06 | 97.41 | 97.51 | 84.02 | 114.30 |
| `lmsbg_postgres.1.u04j95zt81dzp7zec14sgih10` | 74 | 3.10 | 11.12 | 30.51 | 71.77 | 75.91 |
| `lmsbg_rabbitmq.1.2wewbybmkly5so1pzsfyyw4vq` | 74 | 27.03 | 181.05 | 225.48 | 139.93 | 194.00 |
| `lmsbg_traefik.1.p82t8g8cjk8xbn61gfyvjvecr` | 74 | 5.06 | 14.11 | 22.74 | 25.71 | 34.62 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsbg_authnusers-blue` | 74 | 2–2 | 2–2 |
| `lmsbg_authnusers-green` | 74 | 0–0 | 0–2 |
| `lmsbg_postgres` | 74 | 1–1 | 1–1 |
| `lmsbg_rabbitmq` | 74 | 1–1 | 1–1 |
| `lmsbg_traefik` | 74 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8192/ping` | 157 | 157 | 100.00 | 14.38 | 32.00 |
