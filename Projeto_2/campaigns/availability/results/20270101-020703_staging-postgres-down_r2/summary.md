# Resumo de Execução — `20270101-020720_staging-postgres-down_r2`

## Metadados

| Campo | Valor |
|---|---|
| Campanha / Cenário | `availability` / `staging-postgres-down` (rep. `2`) |
| Ambiente / Orquestrador | `staging` / `swarm` |
| Timestamp UTC | `2027-01-01T02:07:20Z` |
| Commit / Branch | `651c6b2d7401` (`main`, dirty=`False`) |
| Protocolo / Autor | `v1.0-frozen` / `Rafael Brandão` |
| Host | `Windows 11`, `16` CPUs, `14188.1` MB RAM |

## Métricas HTTP (k6)

| Pedidos | Débito (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Máx (ms) | Erro (%) | Disponibilidade (%) | Checks (%) |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1518 | 13.92 | 4.03 | 64.86 | 9999.99 | 10001.01 | 1.976 | 98.024 | 98.02 |

*Discriminação de respostas (base de disponibilidade: `5xx+transport`):* `2xx=1488`, `4xx=0`, `5xx=0`, `transporte/timeout=30`.

*Disponibilidade útil (M4u, conta também os `4xx` inesperados):* 98.024 % (`4xx inesperados=0`).

*Âmbito dos pedidos:* phase:measure.

> **Aviso:** o k6 não conseguiu lançar 6 pedidos previstos (VUs esgotados). A carga aplicada foi menor do que a pretendida.

## Disponibilidade por segundo (`k6-timeseries.csv`)

| Segundos medidos | Disponíveis | Disponibilidade (%) | Maior interrupção (s) |
|---:|---:|---:|---:|
| 110 | 80 | 72.727 | 10 |

## Deteção e recuperação (M7)

| Tempo | Valor (s) | Origem do instante |
|---|---:|---|
| TTD | 10.1 | primeira falha observada |
| TTR | 46.1 | primeira amostra boa de cada fonte depois da última falha |

| Instante (UTC) | Evento | Detalhe |
|---|---|---|
| `2027-01-01T02:08:28.914Z` | `fault_injected` | PostgreSQL of lms-books killed and kept down for 40 s |
| `2027-01-01T02:09:09.267Z` | `dependency_returning` | postgres-books started again (1 replica(s)) |
| `2027-01-01T02:09:15.118Z` | `dependency_back` | postgres-books healthy |

## Recursos de Contentores (`docker stats`)

| Contentor | Amostras | CPU Média (%) | CPU p95 (%) | CPU Máx (%) | RAM Média (MiB) | RAM Máx (MiB) |
|---|---:|---:|---:|---:|---:|---:|
| `lms-avail_authnusers.1.wm4l9b14x9dnltzb4yzild87u` | 52 | 5.33 | 11.30 | 18.21 | 334.04 | 339.20 |
| `lms-avail_authnusers.2.w6ei0qjgbddpor3q25brdq4px` | 52 | 5.19 | 11.37 | 14.94 | 338.97 | 344.50 |
| `lms-avail_books-command.1.qqtrcypr9p1cvluxmh1g75xq7` | 52 | 2.85 | 10.62 | 20.96 | 411.41 | 414.00 |
| `lms-avail_books-command.2.rv9p9nn2bhw4f69i1bmy46d3m` | 52 | 2.96 | 6.29 | 32.29 | 419.73 | 426.00 |
| `lms-avail_books-query.1.ewj90qywhhme3d6qrcfxpcwr4` | 52 | 2.78 | 6.23 | 27.32 | 305.26 | 308.00 |
| `lms-avail_books-query.2.l293os7fsydttvct2qmcfzy0z` | 52 | 3.46 | 9.55 | 19.55 | 306.89 | 311.10 |
| `lms-avail_gateway.1.balmzlfmegehdh7jteg7f78zh` | 52 | 4.38 | 9.60 | 11.45 | 79.35 | 92.36 |
| `lms-avail_gateway.2.oix03cjizabtsmznyxu0fnbd8` | 52 | 4.26 | 10.35 | 11.13 | 55.51 | 61.34 |
| `lms-avail_lendings.1.lkipqmiuxnlmfwmpgy5clsfzl` | 52 | 5.13 | 11.81 | 27.95 | 330.52 | 338.10 |
| `lms-avail_lendings.2.qp8wbo25lqk1c3hxwac6f74n1` | 52 | 7.26 | 16.35 | 35.93 | 341.48 | 346.50 |
| `lms-avail_mongo-books.1.rodauz0hblua42g75pu10vbfh` | 52 | 4.37 | 27.16 | 47.28 | 101.79 | 210.20 |
| `lms-avail_postgres-books.1.i0tj2e3cyws68woxdx9j2nuyl` | 15 | 2.24 | 6.54 | 6.63 | 68.94 | 70.06 |
| `lms-avail_postgres-books.1.j94x4k0ybf4qjt9xw42eudab7` | 18 | 2.84 | 9.64 | 25.06 | 52.66 | 57.31 |
| `lms-avail_postgres-lendings.1.zl4vc0ovpdgd0in53cmi26hhn` | 52 | 2.82 | 7.46 | 13.61 | 70.61 | 77.23 |
| `lms-avail_postgres-readers.1.j4j4y115u2ue1682jz5okif22` | 52 | 2.11 | 7.45 | 8.24 | 59.14 | 61.35 |
| `lms-avail_postgres-users.1.va8se1fxsc5tqfekesu3askwc` | 52 | 1.75 | 6.53 | 8.28 | 58.98 | 64.21 |
| `lms-avail_rabbitmq.1.vrym7r1k8i20h5dlmvcemyw7s` | 52 | 23.75 | 180.72 | 268.65 | 169.36 | 227.50 |
| `lms-avail_readers.1.wvqr9qfd5l7oje4lzvevxn3zf` | 52 | 2.42 | 5.55 | 12.59 | 361.25 | 366.60 |
| `lms-avail_readers.2.xph8lwl520jngy8n5cw5xqsay` | 52 | 2.89 | 8.27 | 14.44 | 366.71 | 372.50 |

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
