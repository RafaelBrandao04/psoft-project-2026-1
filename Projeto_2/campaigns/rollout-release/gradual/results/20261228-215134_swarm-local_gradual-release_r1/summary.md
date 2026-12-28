# Resumo de Execução — `20261228-215135_gradual-release_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `gradual-release` (rep. `1`) |
| Ambiente / Orquestrador | `swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T21:51:35Z` |
| Commit / Branch | `fac533ac05fb` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1651 | 9.60 | 10.83 | 24.19 | 35.26 | 279.97 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1651`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 166 | 166 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T21:53:14.675Z` | `stage_changed` | pct=0 |
| `2026-12-28T21:53:45.417Z` | `stage_changed` | pct=10 |
| `2026-12-28T21:54:17.030Z` | `stage_changed` | pct=25 |
| `2026-12-28T21:54:48.782Z` | `stage_changed` | pct=50 |
| `2026-12-28T21:55:19.900Z` | `stage_changed` | pct=100 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsgradual-probe` | 83 | 0.38 | 0.77 | 1.73 | 15.67 | 16.87 |
| `lmsgradual_authnusers.1.l63guxl1w7h9mwzj5ou2i5emc` | 83 | 8.99 | 24.59 | 76.91 | 276.94 | 278.10 |
| `lmsgradual_authnusers.2.szzsly081s4sy9mvi8kb2o7zu` | 83 | 9.64 | 26.49 | 58.05 | 277.01 | 278.00 |
| `lmsgradual_postgres.1.ncodjtuut8sal89275fpup8w3` | 83 | 3.22 | 11.18 | 16.87 | 72.03 | 74.79 |
| `lmsgradual_rabbitmq.1.jwykjc5yhha4507emcd8c2jiv` | 83 | 3.59 | 7.72 | 21.79 | 132.50 | 135.10 |
| `lmsgradual_traefik.1.3hl7ffki8u8jlw9ux3vvzissm` | 83 | 5.13 | 15.74 | 24.04 | 23.77 | 24.83 |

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
| `users_1` | `http://localhost:9121/actuator/health/readiness` | 85 | 85 | 100.00 | 2024.45 | 2032.00 |
| `users_2` | `http://localhost:9122/actuator/health/readiness` | 85 | 85 | 100.00 | 2024.27 | 2043.20 |
