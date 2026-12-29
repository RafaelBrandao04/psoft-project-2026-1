# Testes de Carga em *Staging* — `C-LOAD-STG` (`ODSOFT 3.4`)

> **Issue:** `ISSUE-25` ([#54](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/54)) · **Cadeira:** ODSOFT (`3.4` — 30/150 de C3, 9% global)  
> **Lead:** Daniel Silva (`1231046`) · **Revisão obrigatória:** Rafael Brandão (`1220879`) e Gonçalo Neto (`1260529`)  
> **Protocolo:** [`measurement-protocol.md`](measurement-protocol.md) (`v0.11-pre-freeze` → aguarda `v1.0-frozen`)  
> **Artefactos executáveis:** [`Projeto_2/campaigns/load/`](../../../campaigns/load/README.md)  
> **Estado (`2026-12-29`):** 🟡 **Scripts prontos e ensaiados** em *Staging* com 1 repetição (secção 2.1); resultados oficiais aguardam `#31` (`ISSUE-02`), `#45` (`ISSUE-16`) e congelamento `v1.0-frozen` de `#47`.

---

## 1. Âmbito, Ambiente de *Staging* e Critérios de Aceitação

- **Alvo:** *stack* Docker Swarm `lms-staging` (`http://localhost:8300`, definido em [`staging.env`](../../../infra/environments/staging.env)), com **2 réplicas concorrentes** por serviço aplicacional (`gateway`, `books-command`, `books-query`, `authnusers`, `readers`, `lendings`), limites de `1.0` CPU e `640M` RAM (`-XX:MaxRAMPercentage=55`) e 1 base de dados isolada por serviço.
- **Perfil de carga:** [`load-mix.js`](../../../campaigns/load/load-mix.js) em malha aberta (`constant-arrival-rate`), *warm-up* separado de `30 s`, janela estável de `120 s`, *cool-down* de `30 s`, `n = 3` repetições por nível de carga.
- **Mix `[PROVISÓRIO #31]`:** 90% leituras de catálogo (`GET /api/books/{isbn}`, `POST /api/books/search`, `GET /api/authors?name=...`) e 10% autenticação/escritas (`POST /api/public/login`, `PATCH /api/books/9789720000019` com VU único e *form-encoding*).
- **Dataset:** 10 livros de *bootstrap* comuns a `Projeto_1` e `lms-books` + 1 ISBN dedicado (`9789720000019`) para escritas de carga + 1 ISBN dedicado (`9789720000026`) para sonda `QA-PERF-03`.

| Perfil | Taxa `[PROVISÓRIO #31]` | Latência `p95` | Latência `p99` | Taxa de erro (`M3`) | Disponibilidade (`M4` / `M4u`) | Papel |
|---|---|---|---|---|---|---|
| **Nominal** | `20 req/s` | `≤ 300 ms` | `≤ 600 ms` | `< 1%` | Reportar `M4` e `M4u` | Gate de aprovação em *Staging* (`--ci-gate`) |
| **Pico (`>Y`)** | `60 req/s` (`Y = 40 req/s`) | Comparativo | Comparativo | Monitorizar | Reportar `M4` e `M4u` | Saturação, gargalos e base para `ISSUE-28` (`3.5`) |
| **Propagação CQRS (`QA-PERF-03`)** | Sonda concorrente (20 amostras) | `≤ 1000 ms` (nominal) / `≤ 5000 ms` (pico) | Reportar | `0` timeouts | — | Consistência eventual *command → query* |

---

## 2. Resultados Preliminares (`v0.x`) e Oficiais (`v1.0-frozen`)

> **Regra da secção 1.3 do protocolo:** execuções anteriores ao congelamento `v1.0-frozen` ficam registadas apenas como **preliminares** e não se misturam com medianas oficiais.

### 2.1 Ensaio preliminar de `2026-12-29` (`v0.10-pre-freeze`, `n = 1`)

Swarm local de um nó (Docker 29.1.2, Windows 11, 8 CPUs, 20 GB), *commit* `5ccbfc6`, com o `k6` na mesma máquina.

> **Latências inflacionadas pelo script.** O `load-mix.js` desta versão fazia os 8 *logins* de cada ciclo seguidos. O problema foi encontrado neste ensaio e corrigido na `v0.11` ([protocolo, secção 1.3](measurement-protocol.md#13-versões-e-execuções-anteriores-ao-congelamento)). Estes números validam os scripts e mostram o gargalo; não servem para avaliar o critério nem para comparar com execuções posteriores.

| Perfil | `n` | `throughput` (req/s) | `p50` (ms) | `p95` (ms) | `p99` (ms) | Erro `%` | `M4` / `M4u` `%` | `dropped_iterations` | Evidência |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---|
| Staging nominal (2 répl.) | 1/3 | 19,8 | 10,9 | 525,8 | 908,8 | 0 | 100 / 100 | 0 | [`summary`](../../../campaigns/load/results/20261229-212708_staging-nominal_r1/summary.md) |
| Staging pico (2 répl.) | 1/3 | 59,4 | 11,8 | 546,2 | 816,1 | 0 | 100 / 100 | 0 | [`summary`](../../../campaigns/load/results/20261229-212708_staging-peak_r1/summary.md) |

| `p95` por operação (ms) | Livro por ISBN | Pesquisa | Autores | *Login* | Escrita |
|---|---:|---:|---:|---:|---:|
| Nominal | 54,2 | 39,4 | 51,7 | 1052,6 | 130,5 |
| Pico | 49,2 | 47,6 | 28,8 | 921,3 | 123,1 |

- **Critério nominal não cumprido neste ensaio** (`p95` de 526 ms para 300 ms, `p99` de 909 ms para 600 ms). O excesso vem do *login*: as outras operações ficaram abaixo de 131 ms.
- **Efeito da correção.** Em verificações de 45 s a 20 pedidos/s no mesmo Staging, não arquivadas, o `p95` total passou de 220 ms (rajada) para 107 ms (intercalado, passo 37) e 96 ms (passo 89, o adotado). São curtas e com uma repetição cada; a medição que conta é a da `v0.11`.
- **Por explicar:** mesmo com a rajada, a verificação curta deu 220 ms e a campanha 526 ms. A campanha correu logo depois de criar as segundas réplicas, o que pode ter contado, mas não foi verificado.

### 2.2 Execuções oficiais (`v1.0-frozen`) — *aguarda `#31`, `#45`, `#47`*

| Perfil | Repetições (`n`) | Commit / Digest | `throughput` med. (IQR) | `p50` med. | `p95` med. (min–max) | `p99` med. | Erro `%` | `M4` / `M4u` `%` | Gate |
|---|---:|---|---:|---:|---:|---:|---:|---:|---|
| Staging nominal (2 répl.) | 0/3 | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* |
| Staging pico (2 répl.) | 0/3 | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* |

---

## 3. Análise Operacional, Variabilidade e Gargalos

*A preencher após a campanha:*
1. **Variabilidade entre repetições (`n = 3`):** interpretar mediana, mínimo/máximo, desvio padrão e IQR por operação (`op_get_book_ms`, `op_search_books_ms`, `op_get_author_ms`, `op_login_ms`, `op_write_book_ms`).
2. **Gargalos identificados:** CPU/memória dos contentores em `container-metrics.csv` (Traefik, `books-query`, `books-command`, `authnusers`, PostgreSQL, MongoDB, RabbitMQ) e eventuais `dropped_iterations` do `k6`.
3. **Integração no pipeline (`#44`):** reutilizar `./campaigns/load/run-load.sh --target staging --profile nominal --ci-gate` como etapa de carga em *Staging* caso seja ligada ao pipeline CD.

---

## 4. Ligação Direta à `ISSUE-28` (`#57` — Escalabilidade por Scripts, `ODSOFT 3.5`)

Os limiares de *scale-up* e *scale-down* da `ISSUE-28` (definidos em [`infra/scaling/policy.json`](../../../infra/scaling/policy.json) e documentados em [`scaling-scripts.md`](scaling-scripts.md)) serão derivados diretamente dos números medidos aqui (taxa de saturação, `p95`, CPU% de `books-query` e `authnusers` sob pico `>Y`).

*Tabela de limiares a preencher com os dados reais da campanha.*

---

## 5. Ameaças à Validade e Limitações

1. **Gerador no mesmo host:** quando `k6` e `lms-staging` partilham máquina/VM, registar CPU/RAM em `run-meta.json` e considerar contenção nas latências de cauda (`p99`).
2. **Amostragem de `docker stats` (~2 s):** micro-picos `< 1 s` não são capturados; `M4`/`M4u` assentam no fluxo contínuo de pedidos do `k6`.
3. ***Dataset* sintético reduzido (10 livros):** não representa volume de produção; útil para comparação controlada entre versões/configurações (`2` vs. `4` réplicas na `ISSUE-28`).
4. **Protocolo ainda em `v0.11-pre-freeze`:** limiares `[PROVISÓRIO #31]` e *host* oficial (`#45`) ainda por congelar em `#47`.
