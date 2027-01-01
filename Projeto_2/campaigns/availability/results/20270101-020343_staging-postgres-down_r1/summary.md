# Resumo de Execução — `20270101-020400_staging-postgres-down_r1`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-postgres-down` (rep. `1`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T02:04:00Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1518 | 13.91 | 4.18 | 67.30 | 10000.04 | 10001.02 | 2.635 | 97.365 | 97.36 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1478`, `4xx=0`, `5xx=0`, `transporte/timeout=40`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 97.365 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 6 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 110 | 70 | 63.636 | 14 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 10.3 | primeira falha observada |
| TTR | 56.3 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T02:05:08.732Z` | `fault_injected` | PostgreSQL of lms-books killed and kept down for 40 s |
| `2027-01-01T02:05:49.123Z` | `dependency_returning` | postgres-books started again (1 replica(s)) |
| `2027-01-01T02:05:55.037Z` | `dependency_back` | postgres-books healthy |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.wm4l9b14x9dnltzb4yzild87u` | 52 | 5.05 | 10.56 | 15.07 | 331.27 | 334.20 |
| `lms-avail_authnusers.2.w6ei0qjgbddpor3q25brdq4px` | 52 | 5.28 | 11.79 | 13.48 | 336.88 | 342.20 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 52 | 2.20 | 6.92 | 12.22 | 408.42 | 413.70 |
| `lms-avail_books-command.2.rv9p9nn2bhw4f69i1bmy46d3m` | 52 | 2.95 | 6.06 | 42.94 | 417.91 | 422.30 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 52 | 3.33 | 12.16 | 26.64 | 308.87 | 314.20 |
| `lms-avail_books-query.2.l293os7fsydttvct2qmcfzy0z` | 52 | 2.37 | 5.32 | 16.23 | 306.50 | 308.20 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 52 | 4.43 | 9.52 | 9.90 | 76.72 | 79.10 |
| `lms-avail_gateway.2.oix03cjizabtsmznyxu0fnbd8` | 52 | 4.21 | 9.50 | 10.69 | 51.94 | 68.14 |
| `lms-avail_lendings.1.lkipqmiuxnlmfwmpgy5clsfzl` | 52 | 5.27 | 9.58 | 29.49 | 320.28 | 325.40 |
| `lms-avail_lendings.2.qp8wbo25lqk1c3hxwac6f74n1` | 52 | 6.43 | 13.04 | 17.12 | 330.31 | 335.10 |
| `lms-avail_mongo-books.1.rodauz0hblua42g75pu10vbfh` | 52 | 5.86 | 41.62 | 67.27 | 105.90 | 212.80 |
| `lms-avail_postgres-books.1.i0tj2e3cyws68woxdx9j2nuyl` | 18 | 2.69 | 10.32 | 24.12 | 47.58 | 62.56 |
| `lms-avail_postgres-books.1.pbbogragzilpzbt5k4uyzyjqh` | 15 | 2.15 | 7.68 | 9.00 | 67.61 | 68.59 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 52 | 2.68 | 7.55 | 8.53 | 71.02 | 72.38 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 52 | 2.24 | 6.95 | 9.16 | 58.92 | 60.42 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 52 | 1.37 | 6.34 | 6.63 | 59.56 | 64.18 |
| `lms-avail_rabbitmq.1.vrym7r1k8i20h5dlmvcemyw7s` | 52 | 24.38 | 247.59 | 267.97 | 167.44 | 205.40 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 52 | 2.50 | 6.52 | 6.89 | 360.87 | 365.40 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 52 | 2.16 | 4.85 | 8.21 | 366.85 | 367.60 |

## Réplicas Docker Swarm

| Serviço | Amostras | Ativas (mín–máx) | Desejadas (mín–máx) |
|---|---:|---:|---:|
| `lms-avail_authnusers` | 52 | 2–2 | 2–2 |
| `lms-avail_books-command` | 52 | 2–2 | 2–2 |
| `lms-avail_books-query` | 52 | 2–2 | 2–2 |
| `lms-avail_gateway` | 52 | 2–2 | 2–2 |
| `lms-avail_lendings` | 52 | 2–2 | 2–2 |
| `lms-avail_mongo-books` | 52 | 1–1 | 1–1 |
| `lms-avail_postgres-books` | 52 | 0–1 | 0–1 |
| `lms-avail_postgres-lendings` | 52 | 1–1 | 1–1 |
| `lms-avail_postgres-readers` | 52 | 1–1 | 1–1 |
| `lms-avail_postgres-users` | 52 | 1–1 | 1–1 |
| `lms-avail_rabbitmq` | 52 | 1–1 | 1–1 |
| `lms-avail_readers` | 52 | 2–2 | 2–2 |
