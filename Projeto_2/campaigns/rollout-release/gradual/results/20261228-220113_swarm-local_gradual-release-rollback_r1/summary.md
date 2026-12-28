# Resumo de Execução — `20261228-220114_gradual-release_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `gradual-release` (rep. `1`) |
| Ambiente / Orquestrador | `swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T22:01:14Z` |
| Commit / Branch | `fac533ac05fb` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1351 | 9.56 | 9.32 | 17.68 | 30.02 | 43.77 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1351`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 136 | 136 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T22:02:25.965Z` | `stage_changed` | pct=0 |
| `2026-12-28T22:02:56.975Z` | `stage_changed` | pct=10 |
| `2026-12-28T22:03:27.899Z` | `stage_changed` | pct=25 |
| `2026-12-28T22:03:58.543Z` | `rollback_triggered` | gate_breach_at_25 |
| `2026-12-28T22:03:59.884Z` | `rollback_applied` | enabled=false pct=0 |
| `2026-12-28T22:04:03.158Z` | `rollback_verified` | cohort=100 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsgradual-probe` | 66 | 0.40 | 1.07 | 2.14 | 18.91 | 19.90 |
| `lmsgradual_authnusers.1.l63guxl1w7h9mwzj5ou2i5emc` | 66 | 7.74 | 25.56 | 46.59 | 277.85 | 278.80 |
| `lmsgradual_authnusers.2.szzsly081s4sy9mvi8kb2o7zu` | 66 | 8.17 | 25.66 | 55.96 | 277.72 | 279.20 |
| `lmsgradual_postgres.1.ncodjtuut8sal89275fpup8w3` | 66 | 2.51 | 8.87 | 14.45 | 72.14 | 72.82 |
| `lmsgradual_rabbitmq.1.jwykjc5yhha4507emcd8c2jiv` | 66 | 1.90 | 5.44 | 10.36 | 133.64 | 135.20 |
| `lmsgradual_traefik.1.3hl7ffki8u8jlw9ux3vvzissm` | 66 | 4.80 | 15.64 | 25.27 | 25.68 | 27.00 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsgradual_authnusers` | 66 | 2–2 | 2–2 |
| `lmsgradual_postgres` | 66 | 1–1 | 1–1 |
| `lmsgradual_rabbitmq` | 66 | 1–1 | 1–1 |
| `lmsgradual_traefik` | 66 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `users_1` | `http://localhost:9121/actuator/health/readiness` | 67 | 67 | 100.00 | 2027.06 | 2032.00 |
| `users_2` | `http://localhost:9122/actuator/health/readiness` | 67 | 67 | 100.00 | 2029.63 | 2047.00 |
