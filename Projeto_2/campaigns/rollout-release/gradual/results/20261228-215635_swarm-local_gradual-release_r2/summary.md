# Resumo de Execução — `20261228-215636_gradual-release_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `gradual-release` (rep. `2`) |
| Ambiente / Orquestrador | `swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T21:56:36Z` |
| Commit / Branch | `fac533ac05fb` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1650 | 9.57 | 9.92 | 20.89 | 30.43 | 55.46 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1650`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 166 | 166 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T21:57:52.163Z` | `stage_changed` | pct=0 |
| `2026-12-28T21:58:24.144Z` | `stage_changed` | pct=10 |
| `2026-12-28T21:58:56.400Z` | `stage_changed` | pct=25 |
| `2026-12-28T21:59:28.420Z` | `stage_changed` | pct=50 |
| `2026-12-28T22:00:00.475Z` | `stage_changed` | pct=100 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsgradual-probe` | 83 | 0.59 | 1.07 | 15.17 | 18.45 | 23.29 |
| `lmsgradual_authnusers.1.l63guxl1w7h9mwzj5ou2i5emc` | 83 | 8.00 | 23.64 | 62.35 | 277.63 | 278.30 |
| `lmsgradual_authnusers.2.szzsly081s4sy9mvi8kb2o7zu` | 83 | 8.68 | 30.80 | 54.28 | 277.17 | 278.10 |
| `lmsgradual_postgres.1.ncodjtuut8sal89275fpup8w3` | 83 | 3.17 | 9.46 | 19.90 | 71.99 | 72.54 |
| `lmsgradual_rabbitmq.1.jwykjc5yhha4507emcd8c2jiv` | 83 | 2.39 | 6.97 | 14.17 | 132.89 | 135.90 |
| `lmsgradual_traefik.1.3hl7ffki8u8jlw9ux3vvzissm` | 83 | 5.88 | 26.44 | 35.24 | 25.46 | 29.88 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsgradual_authnusers` | 83 | 2–2 | 2–2 |
| `lmsgradual_postgres` | 83 | 1–1 | 1–1 |
| `lmsgradual_rabbitmq` | 83 | 1–1 | 1–1 |
| `lmsgradual_traefik` | 83 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `users_1` | `http://localhost:9121/actuator/health/readiness` | 85 | 85 | 100.00 | 2026.29 | 2032.00 |
| `users_2` | `http://localhost:9122/actuator/health/readiness` | 85 | 85 | 100.00 | 2025.92 | 2032.00 |
