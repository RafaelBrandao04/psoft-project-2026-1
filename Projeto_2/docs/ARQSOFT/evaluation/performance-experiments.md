# Avaliação Experimental de Desempenho e Escalabilidade — `EXP-PERF-01` (`ARQSOFT 2.4`)

> **Issue:** `ISSUE-25` ([#54](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/54)) · **Cadeira:** ARQSOFT (`2.4` — 12,5% nominal, até 18% na grelha)  
> **Lead:** Daniel Silva (`1231046`) · **Revisão obrigatória:** Rafael Brandão (`1220879`) e Gonçalo Neto (`1260529`)  
> **Desenho base:** [`experimental-evaluation-design.md`](experimental-evaluation-design.md) · **Decisões ADD avaliadas:** [`TM-01`, `TM-02`, `TM-03`](../system-to-be/ADD/add-iteracao-1-perf-apiled.md) (`ISSUE-03`)  
> **Artefactos reutilizados de ODSOFT (`C1`):** [`Projeto_2/campaigns/load/`](../../../campaigns/load/README.md) e [`measurement-protocol.md`](../../ODSOFT/measurement/measurement-protocol.md) (`v0.10-pre-freeze`, *por atualizar para `v1.0-frozen` + SHA*)  
> **Estado (`2026-12-29`):** 🟡 **Fase A concluída** — scripts comparáveis prontos (`monolith-bench.yml`, `load-mix.js`, `measure_propagation_lag.py`, `run-campaign.sh`); medições oficiais aguardam `#31`, `#45` e `#47`.

---

## 1. Questões Arquiteturais e Cenários Avaliados

| Cenário / Decisão | Questão Experimental | Como é medido |
|---|---|---|
| **`QA-PERF-01`** (`TM-01` CQRS + `TM-02` MongoDB) | Em pico `>Y` (`60 req/s`, mix 90% leituras), o paralelismo multi-instância e a desnormalização no MongoDB compensam o *overhead* de rede/gateway/serialização face ao monólito `Projeto_1`? | Comparação `P1` vs. `P2 (1 inst.)` vs. `P2 (2 réplicas)`, discriminando `op_get_book_ms` vs. `op_search_books_ms` (gargalo **B3** `LIKE '%x%'` do P1). |
| **`QA-PERF-02`** (`TM-01` CQRS isolamento) | Durante pico de leituras, as escritas (`PATCH /api/books/9789720000019`) permanecem isoladas e dentro do SLA? | `op_write_book_ms` (cenário `catalog_writes`, VU único, `If-Match`) sob carga nominal e pico. |
| **`QA-PERF-03`** (`TM-01` consistência eventual) | Qual o atraso de propagação *command → Outbox → RabbitMQ → query/MongoDB*? | [`measure_propagation_lag.py`](../../../campaigns/load/measure_propagation_lag.py) em carga nominal (`≤ 1 s` `[PROVISÓRIO #31]`) e pico (`≤ 5 s` `[PROVISÓRIO #31]`). |

---

## 2. Comparação Controlada (P1 vs. P2 1 instância vs. P2 ≥2 réplicas)

Todas as configurações correm no **mesmo *hardware***, com os mesmos limites por contentor aplicacional (`1.0` CPU, `640M` RAM, `-XX:MaxRAMPercentage=55`), mesmo *dataset* (10 livros de *bootstrap*), *warm-up* separado de `30 s`, janela de `120 s` e `n = 3` repetições.

### 2.1 Resultados (`v1.0-frozen` — *por executar*)

| Configuração | Perfil | `throughput` med. (req/s) | `p50` (ms) | `p95` (ms) | `p99` (ms) | `op_get_book` p95 | `op_search_books` p95 | `op_write_book` p95 (`QA-PERF-02`) | Erro `%` |
|---|---|---:|---:|---:|---:|---:|---:|---:|---:|
| **Monólito P1** (H2, 1 inst.) | Nominal | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* |
| **P2 (1 instância/serviço)** | Nominal | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* |
| **P2 (2 réplicas/serviço)** | Nominal | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* |
| **Monólito P1** (H2, 1 inst.) | Pico `>Y` | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* |
| **P2 (1 instância/serviço)** | Pico `>Y` | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* |
| **P2 (2 réplicas/serviço)** | Pico `>Y` | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* |

### 2.2 Propagação CQRS (`QA-PERF-03` — *por executar*)

| Perfil | Amostras OK | Timeouts | `p50` (ms) | `p95` (ms) | `p99` (ms) | Critério provisório |
|---|---:|---:|---:|---:|---:|---|
| Nominal (`20 req/s`) | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | `p95 ≤ 1000 ms` |
| Pico (`60 req/s`) | *pendente* | *pendente* | *pendente* | *pendente* | *pendente* | `p95 ≤ 5000 ms` |

---

## 3. Validade da Comparação: H2 *in-memory* (P1) vs. PostgreSQL + MongoDB + RabbitMQ + Traefik (P2)

> **Declaração obrigatória (`C1` / `experimental-evaluation-design.md` §3.2):** [`Projeto_1/pom.xml`](../../../../Projeto_1/pom.xml) inclui apenas `com.h2database:h2` (**H2 em memória**). O sistema P2 utiliza **PostgreSQL (durável) + MongoDB (read model) + RabbitMQ (Outbox/eventos) + Traefik (gateway)** com múltiplas saltos de rede e serialização HTTP/JSON.

- **Impacto esperado:** com apenas 10 livros de *bootstrap*, o H2 em memória elimina I/O de disco e latência de rede entre aplicação e BD, favorecendo o monólito P1 sobretudo em latências unitárias (`p50`).
- **Fronteira `C1`:** um ganho inferior a 25% ou uma regressão medida em `P2 (1 inst.)` face ao P1 é admissível e esperada como manifestação do *overhead* de distribuição — o valor da avaliação está em separar esse *overhead* (`P1 → P2 1 inst.`) do efeito da escalabilidade horizontal (`P2 1 inst. → P2 2 répl.`) e em explicar causalmente os números.

---

## 4. Revisão Crítica das Decisões ADD (`TM-01..TM-03`) — *a preencher após execução*

- **`TM-01` (CQRS):** confirmar se `op_write_book_ms` fica isolado do pico de leitura (`QA-PERF-02`) e se o atraso de propagação (`QA-PERF-03`) é aceitável.
- **`TM-02` (MongoDB):** comparar `op_search_books_ms` (`LIKE` no P1 vs. índices MongoDB no P2) e declarar o efeito da dimensão do catálogo (10 livros).
- **`TM-03` (Traefik / API-led):** quantificar o *overhead* do salto extra no *gateway* e propor melhorias (ex.: pools HTTP, índices, cache ou *scaling* em `ISSUE-28`) para consolidar em `ISSUE-29` (`#58`).
