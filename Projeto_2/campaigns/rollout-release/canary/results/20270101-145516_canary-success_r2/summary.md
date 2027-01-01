# Resumo de Execução — `20270101-145548_canary-success_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `canary-success` (rep. `2`) |
| Ambiente / Orquestrador | `canary-swarm-local` / `swarm` |
| Timestamp UTC | `2027-01-01T14:55:48Z` |
| Commit / Branch | `f76d771f2ca6` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 2467 | 10.00 | 7.22 | 19.03 | 32.26 | 129.77 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=2467`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 248 | 248 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T14:56:21.460Z` | `canary_started` | 2.0.2-2976eaf on green, live 2.0.2-fe3eee9 |
| `2027-01-01T14:56:51.095Z` | `candidate_ready` | 2 replicas per role UP in Traefik |
| `2027-01-01T14:56:54.155Z` | `step_10` | 10 % of the requests on green |
| `2027-01-01T14:57:30.322Z` | `step_25` | 25 % of the requests on green |
| `2027-01-01T14:58:05.962Z` | `step_50` | 50 % of the requests on green |
| `2027-01-01T14:58:41.600Z` | `step_100` | 100 % of the requests on green |
| `2027-01-01T14:59:27.324Z` | `promoted` | 2.0.2-2976eaf live on green; 2.0.2-fe3eee9 scaled to 0 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmscanary-k6` | 118 | 2.37 | 3.34 | 4.95 | 21.29 | 23.68 |
| `lmscanary_authnusers.1.pnjoxvh9gadc090iwgcofgc43` | 119 | 2.01 | 6.94 | 20.65 | 339.31 | 346.00 |
| `lmscanary_books-command-blue.1.4c2xlk9yw2g25tfeadpzgien3` | 104 | 2.43 | 6.15 | 18.63 | 409.93 | 412.70 |
| `lmscanary_books-command-blue.2.ww48nnu73tsliev7uh1j7g5tc` | 104 | 2.34 | 6.51 | 12.84 | 393.76 | 398.50 |
| `lmscanary_books-command-green.1.psb5h32wbttbqsvcr2hkgmn9f` | 104 | 30.16 | 280.35 | 310.99 | 354.55 | 376.00 |
| `lmscanary_books-command-green.2.ku92hv958fj34vnkjt6c1rvl0` | 104 | 31.11 | 274.32 | 367.41 | 353.75 | 374.90 |
| `lmscanary_books-query-blue.1.d7v5lv9smt6bbzj2eh1dwp1jg` | 104 | 3.44 | 10.31 | 33.99 | 318.18 | 320.30 |
| `lmscanary_books-query-blue.2.bctykvqamx2xdaegqe2m06q8v` | 104 | 3.58 | 10.20 | 63.65 | 309.39 | 315.70 |
| `lmscanary_books-query-green.1.bpzvb3csjzwb0xm427bwxj28t` | 104 | 29.97 | 290.45 | 381.41 | 278.81 | 297.60 |
| `lmscanary_books-query-green.2.uwoad3x0c6ni82ct2e7vmjye4` | 104 | 30.79 | 321.65 | 377.80 | 281.58 | 300.60 |
| `lmscanary_mongo.1.1tvj2a5x5dm0f1x0zh31f4tsz` | 119 | 10.67 | 50.44 | 80.74 | 86.10 | 193.60 |
| `lmscanary_postgres.1.2to6fkfv93ht9y1ib05mjhgvk` | 119 | 2.53 | 8.89 | 17.63 | 124.99 | 140.00 |
| `lmscanary_rabbitmq.1.lqi4dkdw0h8tusl9z7rwycszg` | 119 | 26.52 | 246.09 | 274.01 | 153.74 | 217.20 |
| `lmscanary_traefik.1.apttnedxw86hl5fjex1sugnbf` | 119 | 4.60 | 13.46 | 34.18 | 31.72 | 44.09 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmscanary_authnusers` | 119 | 1–1 | 1–1 |
| `lmscanary_books-command-blue` | 119 | 0–2 | 0–2 |
| `lmscanary_books-command-green` | 119 | 0–2 | 0–2 |
| `lmscanary_books-query-blue` | 119 | 0–2 | 0–2 |
| `lmscanary_books-query-green` | 119 | 0–2 | 0–2 |
| `lmscanary_mongo` | 119 | 1–1 | 1–1 |
| `lmscanary_postgres` | 119 | 1–1 | 1–1 |
| `lmscanary_rabbitmq` | 119 | 1–1 | 1–1 |
| `lmscanary_traefik` | 119 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `gateway` | `http://localhost:8190/ping` | 248 | 248 | 100.00 | 11.14 | 26.26 |
