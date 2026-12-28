# Resumo de Execução — `20261228-220534_gradual-release_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `rollout-release` / `gradual-release` (rep. `2`) |
| Ambiente / Orquestrador | `swarm-local` / `swarm` |
| Timestamp UTC | `2026-12-28T22:05:34Z` |
| Commit / Branch | `fac533ac05fb` (`main`, dirty=`True`) |
| Protocolo / Autor | `v0.10-pre-freeze` / `Daniel Silva` |
| Host | `Windows 11`, `8` CPUs, `20259.3` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1350 | 9.70 | 8.91 | 13.66 | 17.28 | 30.23 | 0.000 | 100.000 | 100.00 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1350`, `4xx=0`, `5xx=0`, `transporte/timeout=0`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 100.000 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 136 | 136 | 100.000 | 0 |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2026-12-28T22:06:38.681Z` | `stage_changed` | pct=0 |
| `2026-12-28T22:07:09.379Z` | `stage_changed` | pct=10 |
| `2026-12-28T22:07:40.717Z` | `stage_changed` | pct=25 |
| `2026-12-28T22:08:10.494Z` | `rollback_triggered` | gate_breach_at_25 |
| `2026-12-28T22:08:10.973Z` | `rollback_applied` | enabled=false pct=0 |
| `2026-12-28T22:08:13.834Z` | `rollback_verified` | cohort=100 |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lmsgradual-probe` | 68 | 0.46 | 0.70 | 3.86 | 18.18 | 19.30 |
| `lmsgradual_authnusers.1.l63guxl1w7h9mwzj5ou2i5emc` | 68 | 6.78 | 18.76 | 53.21 | 278.32 | 279.70 |
| `lmsgradual_authnusers.2.szzsly081s4sy9mvi8kb2o7zu` | 68 | 6.72 | 18.74 | 52.97 | 278.20 | 279.00 |
| `lmsgradual_postgres.1.ncodjtuut8sal89275fpup8w3` | 68 | 2.18 | 6.98 | 13.74 | 72.02 | 72.55 |
| `lmsgradual_rabbitmq.1.jwykjc5yhha4507emcd8c2jiv` | 68 | 2.44 | 4.90 | 6.35 | 134.75 | 135.90 |
| `lmsgradual_traefik.1.3hl7ffki8u8jlw9ux3vvzissm` | 68 | 3.31 | 9.03 | 11.70 | 25.87 | 26.66 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lmsgradual_authnusers` | 68 | 2–2 | 2–2 |
| `lmsgradual_postgres` | 68 | 1–1 | 1–1 |
| `lmsgradual_rabbitmq` | 68 | 1–1 | 1–1 |
| `lmsgradual_traefik` | 68 | 1–1 | 1–1 |

## Probes HTTP (`/actuator/health`)

| Probe | URL | Amostras | 2xx | Disponibilidade (%) | Latência Média (ms) | Latência p95 (ms) |
|---|---|---:|---:|---:|---:|---:|
| `users_1` | `http://localhost:9121/actuator/health/readiness` | 69 | 69 | 100.00 | 2025.83 | 2047.00 |
| `users_2` | `http://localhost:9122/actuator/health/readiness` | 69 | 69 | 100.00 | 2025.14 | 2041.00 |
