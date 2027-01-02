# Avaliação Experimental de Desempenho e Escalabilidade — `EXP-PERF-01` (`ARQSOFT 2.4`)

> **Issue:** `ISSUE-25` ([#54](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/54)) · **Cadeira:** ARQSOFT (`2.4` — 12,5% nominal, até 18% na grelha)  
> **Lead:** Daniel Silva (`1231046`) · **Revisão:** Rafael Brandão (`1220879`), nas decisões `TM-01` e `TM-02`; Gonçalo Neto (`1260529`), na revisão cruzada da `#58`  
> **Desenho base:** [`experimental-evaluation-design.md`](experimental-evaluation-design.md) · **Decisões ADD avaliadas:** [`TM-01`, `TM-02`, `TM-03`](../system-to-be/ADD/add-iteracao-1-perf-apiled.md) (`ISSUE-03`)  
> **Artefactos reutilizados de ODSOFT (`C1`):** [`Projeto_2/campaigns/load/`](../../../campaigns/load/README.md) e [`measurement-protocol.md`](../../ODSOFT/measurement/measurement-protocol.md) (`v1.0-frozen`, `2026-12-30`)  
> **Estado (`2026-12-31`):** 🟢 **Medições oficiais feitas**, com 3 repetições e a `v1.0-frozen`. Decisões revistas com o Rafael, autor do `TM-01` e do `TM-02`.

**Em resumo:**

| Pergunta | Resposta |
|---|---|
| `QA-PERF-01`: o P2 é 25 % melhor do que o P1 no pico? | **Não.** O débito é igual e o `p95` é 1,10 vezes o do P1 com 1 réplica e 1,37 vezes com 2 |
| `QA-PERF-02`: as escritas aguentam o pico de leituras? | **Sim:** `p95` de 62 ms, para um limite de 300 ms |
| `QA-PERF-03`: a consulta vê depressa o que se escreveu? | **Sim:** `p95` de 0,36 s no pico, para um limite de 5 s |
| `TM-02`: o MongoDB compensa num catálogo grande? | **Não pela rapidez:** empata com o PostgreSQL, se este tiver os mesmos índices |

---

## 1. Questões Arquiteturais e Cenários Avaliados

| Cenário / Decisão | Questão Experimental | Como é medido |
|---|---|---|
| **`QA-PERF-01`** (`TM-01` CQRS + `TM-02` MongoDB) | Em pico `>Y` (`60 req/s`, mix 90% leituras), o paralelismo multi-instância e a desnormalização no MongoDB compensam o *overhead* de rede/gateway/serialização face ao monólito `Projeto_1`? | Comparação `P1` vs. `P2 (1 inst.)` vs. `P2 (2 réplicas)`, discriminando `op_get_book_ms` vs. `op_search_books_ms` (gargalo **B3** `LIKE '%x%'` do P1). |
| **`QA-PERF-02`** (`TM-01` CQRS isolamento) | Durante pico de leituras, as escritas (`PATCH /api/books/9789720000019`) permanecem isoladas e dentro do SLA? | `op_write_book_ms` (cenário `catalog_writes`, VU único, `If-Match`) sob carga nominal e pico. |
| **`QA-PERF-03`** (`TM-01` consistência eventual) | Qual o atraso de propagação *command → Outbox → RabbitMQ → query/MongoDB*? | [`measure_propagation_lag.py`](../../../campaigns/load/measure_propagation_lag.py) em carga nominal (`≤ 1 s` `[PRESSUPOSTO #31]`) e pico (`≤ 5 s` `[PRESSUPOSTO #31]`). |

---

## 2. Comparação Controlada (P1 vs. P2 1 instância vs. P2 ≥2 réplicas)

Todas as configurações correm no **mesmo *hardware***, com os mesmos limites por contentor aplicacional (`1.0` CPU, `640M` RAM, `-XX:MaxRAMPercentage=55`), mesmo *dataset* (10 livros de *bootstrap*), *warm-up* separado de `30 s`, janela de `120 s` e `n = 3` repetições.

### 2.1 Resultados (`v1.0-frozen`, `n = 3`, noite de `2026-12-30` para `31`)

*Commit* `55bc040`, sem alterações por submeter. Mediana das 3 repetições, com mínimo e máximo no `p95`. Nas 18 execuções houve 0 erros e o `k6` lançou todos os pedidos previstos.

| Configuração | Perfil | Débito (req/s) | `p50` (ms) | `p95` (ms) | `p99` (ms) | Evidência |
|---|---|---:|---:|---:|---:|---|
| **Monólito P1** (H2, 1 inst.) | Nominal | 19,99 | 4,70 | 84,84 (83,71–84,93) | 101,06 | [resumo](../../../campaigns/load/results/p1-nominal-summary.md) |
| **P2, 1 réplica por serviço** | Nominal | 19,98 | 6,57 | 89,34 (88,98–93,80) | 148,01 | [resumo](../../../campaigns/load/results/p2-1replica-nominal-summary.md) |
| **P2, 2 réplicas por serviço** | Nominal | 19,97 | 8,66 | 107,60 (106,77–109,03) | 183,45 | [resumo](../../../campaigns/load/results/staging-nominal-summary.md) |
| **Monólito P1** (H2, 1 inst.) | Pico | 59,97 | 3,46 | 85,63 (85,31–85,81) | 142,88 | [resumo](../../../campaigns/load/results/p1-peak-summary.md) |
| **P2, 1 réplica por serviço** | Pico | 59,93 | 5,59 | 94,53 (93,31–98,21) | 154,62 | [resumo](../../../campaigns/load/results/p2-1replica-peak-summary.md) |
| **P2, 2 réplicas por serviço** | Pico | 59,92 | 6,93 | 116,95 (110,89–123,63) | 189,01 | [resumo](../../../campaigns/load/results/staging-peak-summary.md) |

![p95 do P1 e do P2 com 1 e 2 réplicas, em carga nominal e no pico](../../../campaigns/load/results/charts/p1-vs-p2-p95.svg)

| `p95` por operação (ms) | Perfil | Livro por ISBN | Pesquisa | Autores | *Login* | Escrita (`QA-PERF-02`) |
|---|---|---:|---:|---:|---:|---:|
| Monólito P1 | Nominal | 7,4 | 8,6 | 7,4 | 123,6 | 10,3 |
| P2, 1 réplica | Nominal | 11,1 | 11,9 | 13,3 | 172,6 | 26,4 |
| P2, 2 réplicas | Nominal | 18,7 | 23,7 | 22,0 | 220,4 | 55,2 |
| Monólito P1 | Pico | 9,4 | 12,6 | 6,3 | 222,3 | 23,9 |
| P2, 1 réplica | Pico | 11,4 | 12,8 | 11,8 | 180,9 | 36,8 |
| P2, 2 réplicas | Pico | 18,8 | 19,0 | 17,5 | 240,1 | 61,5 |

![p95 por operação no pico, para as três configurações](../../../campaigns/load/results/charts/p95-by-operation-peak.svg)

O traço vai do mínimo ao máximo das 3 repetições. As escritas são 2 % dos pedidos: cerca de 48 por repetição em carga nominal e 145 no pico. O `p95` nominal das escritas depende, por isso, de 2 ou 3 pedidos e é apenas indicativo. O *login* do P1 foi o que mais variou (198 a 455 ms), por isso a diferença entre o *login* do P1 e o do P2 não é conclusiva. Os dois gráficos geram-se a partir dos dados com o [`plot_load.py`](../../../campaigns/load/plot_load.py).

| Recursos no pico | CPU do serviço mais carregado | Memória de todos os contentores |
|---|---:|---:|
| Monólito P1 | 56,6 % (o monólito) | 0,4 GiB |
| P2, 1 réplica | 48,3 % (`authnusers`) | 2,4 GiB |
| P2, 2 réplicas | 32,5 % por réplica (`authnusers`) | 4,1 GiB |

**`QA-PERF-01` não é cumprido.** O critério pedia mais 25 % de débito ou menos 25 % no `p95` do que o P1 ([comparação no pico](../../../campaigns/load/results/compare-p1-vs-staging-2replicas-peak.md)):

- **O débito não podia mostrar diferença.** A carga é fixa, e a 60 pedidos/s nenhuma das configurações satura: todas respondem a tudo.
- **O preço da distribuição** (P1 para P2 com 1 réplica, [comparação](../../../campaigns/load/results/compare-p1-vs-p2-1replica-peak.md)) é de cerca de 2 ms na mediana e de 9 ms no `p95`. Inclui o *gateway*, a rede e bases de dados a sério, em vez de H2 em memória.
- **A segunda réplica piora a latência** ([comparação](../../../campaigns/load/results/compare-p2-1replica-vs-2replicas-peak.md)): mais 22 ms no `p95`. Sem saturação não há trabalho a mais para repartir, e o dobro dos contentores disputa os mesmos 8 CPU lógicos com o `k6`. A causa é uma interpretação: o CPU livre do *host* não foi medido.
- **A segunda réplica continua a valer pela disponibilidade:** com ela, a queda de uma réplica dá 0 % de leituras falhadas ([medição](availability-experiments.md)).

**O débito máximo do P1 ficou por medir.** Fizeram-se três escadas exploratórias de 60 a 220 pedidos/s no P1, e nenhuma serve para o quantificar. Na [primeira](../../../campaigns/load/results/20261231-004132_p1-staircase_r1/stages-summary.md) a JVM acabara de arrancar. Nas outras duas ([1.ª](../../../campaigns/load/results/20261231-005948_p1-staircase-warm_r1/stages-summary.md), [2.ª](../../../campaigns/load/results/20261231-013044_p1-staircase-warm_r2/stages-summary.md)) o portátil estava muito mais lento: a 60 pedidos/s, o P1 gastou 88 % e 99 % do CPU, em vez dos 57 % da medição oficial.

O que se pode dizer, como indicação: nessas condições mais lentas, o P1 não passou de 59 respostas/s, enquanto o P2 com 2 réplicas chegou a 134 e 135 quando se pediram 140, embora já com um `p95` acima de 1,5 s e, na segunda escada, com 10 *logins* falhados nesse patamar. Acima dele, as duas escadas do P2 tiveram centenas de *logins* com `503`. **Aponta para que a vantagem do P2 esteja na capacidade, e não na latência, mas não o prova** nem altera o resultado do `QA-PERF-01`. E não seria uma vantagem gratuita: o P1 tem 1 CPU de limite, e o P2 tem 1 por réplica de cada serviço. À velocidade normal, o Staging satura [entre 140 e 180 pedidos/s](../../ODSOFT/measurement/load-testing-staging.md#3-análise-operacional-variabilidade-e-gargalos).

### 2.2 Propagação CQRS (`QA-PERF-03`)

| Configuração | Perfil | Amostras | *Timeouts* | `p95` das 3 repetições (ms) | Limite | Resultado |
|---|---|---:|---:|---:|---:|---|
| P2, 1 réplica | Nominal | 60/60 | 0 | 416 · 386 · 377 | 1 000 ms | **Cumprido** |
| P2, 2 réplicas | Nominal | 60/60 | 0 | 328 · 344 · 347 | 1 000 ms | **Cumprido** |
| P2, 1 réplica | Pico | 60/60 | 0 | 390 · 361 · 346 | 5 000 ms | **Cumprido** |
| P2, 2 réplicas | Pico | 60/60 | 0 | 361 · 346 · 360 | 5 000 ms | **Cumprido** |

O atraso não aumenta com a carga.

### 2.3 Ensaio preliminar de `2026-12-29` (`v0.10-pre-freeze`, `n = 1`)

Uma repetição por configuração, na mesma máquina, *commit* `5ccbfc6`: 28 809 pedidos, 0 erros. **As latências totais estão inflacionadas:** o `load-mix.js` desta versão fazia os *logins* em rajadas de 8 (corrigido na `v0.11`, [protocolo, secção 1.3](../../ODSOFT/measurement/measurement-protocol.md#13-versões-e-execuções-anteriores-ao-congelamento)). As três configurações receberam a mesma carga, por isso comparam-se entre si, mas não com execuções posteriores.

| Configuração | Perfil | `throughput` (req/s) | `p50` (ms) | `p95` (ms) | `p99` (ms) | Livro p95 | Pesquisa p95 | Escrita p95 | Evidência |
|---|---|---:|---:|---:|---:|---:|---:|---:|---|
| Monólito P1 | Nominal | 19,9 | 7,6 | 237,3 | 688,3 | 66,9 | 11,8 | 79,3 | [`summary`](../../../campaigns/load/results/20261229-210330_p1-nominal_r1/summary.md) |
| P2, 1 instância | Nominal | 19,9 | 10,1 | 781,7 | 1350,4 | 31,3 | 33,8 | 78,1 | [`summary`](../../../campaigns/load/results/20261229-211734_p2-1replica-nominal_r1/summary.md) |
| P2, 2 réplicas | Nominal | 19,8 | 10,9 | 525,8 | 908,8 | 54,2 | 39,4 | 130,5 | [`summary`](../../../campaigns/load/results/20261229-212708_staging-nominal_r1/summary.md) |
| Monólito P1 | Pico | 59,6 | 19,5 | 672,8 | 901,6 | 197,1 | 31,7 | 262,9 | [`summary`](../../../campaigns/load/results/20261229-210330_p1-peak_r1/summary.md) |
| P2, 1 instância | Pico | 58,0 | 9,5 | 1174,1 | 4328,2 | 30,6 | 46,8 | 84,5 | [`summary`](../../../campaigns/load/results/20261229-211734_p2-1replica-peak_r1/summary.md) |
| P2, 2 réplicas | Pico | 59,4 | 11,8 | 546,2 | 816,1 | 49,2 | 47,6 | 123,1 | [`summary`](../../../campaigns/load/results/20261229-212708_staging-peak_r1/summary.md) |

| Propagação CQRS | Perfil | Amostras OK | `p50` (ms) | `p95` (ms) | `p99` (ms) | Critério |
|---|---|---:|---:|---:|---:|---|
| P2, 1 instância | Nominal | 20/20 | 273,5 | 334,3 | 430,1 | cumprido (`≤ 1000 ms`) |
| P2, 2 réplicas | Nominal | 20/20 | 273,5 | 378,9 | 438,2 | cumprido (`≤ 1000 ms`) |
| P2, 1 instância | Pico | 20/20 | 304,5 | 393,4 | 429,1 | cumprido (`≤ 5000 ms`) |
| P2, 2 réplicas | Pico | 20/20 | 288,5 | 469,8 | 481,2 | cumprido (`≤ 5000 ms`) |

O que o ensaio sugeria. **A medição oficial (secção 2.1) não confirmou o segundo ponto:** a consulta por ISBN também é mais lenta no P2. Os outros três mantêm-se, embora no pico as escritas do P1 continuem mais rápidas em valor absoluto:
- **O gargalo é a autenticação, não o catálogo.** No pico com 1 instância, o `lms-authnusers` gastou em média 88 % do seu CPU e o *login* teve `p95` de 4,9 s. Com 2 réplicas, cada uma ficou perto de 50 % e o `p95` do *login* desceu para 0,9 s.
- **CQRS e MongoDB ajudam a consulta por ISBN no pico** (`p95` de 197 ms no P1 para 31 e 49 ms no P2), mas não a pesquisa: com 10 livros, o `LIKE` em H2 foi mais rápido (32 ms) do que o MongoDB atrás do *gateway* (47 e 48 ms). Este *dataset* não chega para mostrar o gargalo B3.
- **As escritas ficam mais isoladas do pico no P2:** o `p95` do `PATCH` passou de 79 para 263 ms no P1 e quase não mudou no P2.
- **Em carga nominal, o P1 teve melhor `p95` total** (237 ms contra 782 e 526 ms), com a ressalva da rajada.

### 2.4 Pesquisa num catálogo grande (`C-CATALOG`)

O MongoDB foi escolhido a pensar na pesquisa num catálogo grande, o que 10 livros não mostram. Mediu-se a mesma pesquisa sobre os mesmos 5 012 livros no MongoDB e no PostgreSQL do `lms-books`, sem mais carga ([regras, fixadas antes de medir](../../ODSOFT/measurement/measurement-protocol.md#44-cenário-complementar-c-catalog-pesquisa-num-catálogo-grande-experimental); [dados](../../../campaigns/load/results/20261231-012058_c-catalog/summary.md)). Não se usou o P1, porque tem H2 em memória.

| Base de dados | `p50` (ms) | `p95`, ms (mín.–máx.) |
|---|---:|---:|
| MongoDB | 0,82 | 1,87 (1,58–1,91) |
| PostgreSQL, com índices equivalentes | 0,56 | 1,72 (1,66–2,06) |
| PostgreSQL, com os índices que o serviço cria | 4,99 | 11,13 (10,09–12,03) |

- **Pela regra do protocolo, há empate, e um empate conta como o MongoDB não ganhar.** Os intervalos das repetições sobrepõem-se.
- **O que acelera a pesquisa é o índice, e não a base de dados.** O MongoDB só parece seis vezes mais rápido face ao PostgreSQL atual, que lê a tabela toda porque o serviço não lhe cria índices de pesquisa.
- **Por filtro, os resultados dividem-se:** o PostgreSQL ganha por género e por autor; o MongoDB ganha por título (0,85 ms contra 3,11 ms).
- **Todos estes tempos são pequenos.** Até os 11 ms do pior caso são pouco ao lado dos cerca de 200 ms de um *login*.
- **A máquina estava mais lenta** do que nas medições da secção 2.1. A comparação mantém-se, porque as bases foram medidas alternadamente na mesma execução, mas os valores absolutos podem ser melhores noutra altura.
- **Não se mediu** o mapeamento objeto-relacional, vários clientes em simultâneo, nem catálogos maiores. Os ficheiros do cenário ainda não estavam submetidos quando correu (`dirty = true` no `run-meta.json`); o código dos serviços era o do *commit* `55bc040`.

---

## 3. Validade da Comparação: H2 *in-memory* (P1) vs. PostgreSQL + MongoDB + RabbitMQ + Traefik (P2)

> **Diferença declarada** ([desenho experimental, secção 3](experimental-evaluation-design.md#3-regras-de-comparação-justa-monólito-p1-vs-microserviços-p2)): [`Projeto_1/pom.xml`](../../../../Projeto_1/pom.xml) inclui apenas `com.h2database:h2` (**H2 em memória**). O sistema P2 utiliza **PostgreSQL (durável) + MongoDB (read model) + RabbitMQ (Outbox/eventos) + Traefik (gateway)** com múltiplos saltos de rede e serialização HTTP/JSON.

- **Impacto esperado:** com apenas 10 livros de *bootstrap*, o H2 em memória elimina I/O de disco e latência de rede entre aplicação e BD, favorecendo o monólito P1 sobretudo em latências unitárias (`p50`).
- **Fronteira `C1`:** um ganho inferior a 25% ou uma regressão medida em `P2 (1 inst.)` face ao P1 é admissível e esperada como manifestação do *overhead* de distribuição — o valor da avaliação está em separar esse *overhead* (`P1 → P2 1 inst.`) do efeito da escalabilidade horizontal (`P2 1 inst. → P2 2 répl.`) e em explicar causalmente os números.
- **O *login* do P2 mudou depois destas medições.** Foram feitas com o `open-in-view` ativo no `lms-authnusers`, em que cada *login* ocupava uma ligação à BD também durante o bcrypt. Está desligado desde `2027-01-01` (`c12d535`, `#37`). O efeito sob carga não foi medido; deve contar sobretudo perto da saturação, e não a 20 e 60 pedidos/s ([desvios do protocolo](../../ODSOFT/measurement/measurement-protocol.md#14-desvios-das-campanhas-oficiais)).

---

## 4. Revisão Crítica das Decisões ADD (`TM-01..TM-03`)

| Decisão | O que se esperava | O que se mediu | Revisão |
|---|---|---|---|
| **`TM-01` CQRS** | Consultas mais rápidas e escritas protegidas do pico | Consultas iguais ou mais lentas do que no P1. No pico, a escrita fica 2,3 vezes mais lenta no P1 e 1,4 e 1,1 vezes no P2 com 1 e 2 réplicas (indicativo: há poucas escritas em carga nominal), mas em valor absoluto o P1 continua mais rápido (24 ms contra 62 ms) | **Mantém-se pelo isolamento e pela disponibilidade, e não pela rapidez.** O atraso de propagação (0,36 s) é aceitável |
| **`TM-02` MongoDB** | Pesquisa mais rápida num catálogo grande | Empate com o PostgreSQL com índices equivalentes, com 5 000 livros | **O argumento da rapidez cai.** A alternativa A2.1 (PostgreSQL) servia, com menos uma tecnologia para operar. **Mantém-se:** trocar não tinha ganho medido e obrigava a refazer a projeção e a repetir as campanhas de falha que a validaram. Num projeto novo, começava-se pela A2.1 |
| **`TM-03` *gateway*** | Custo pequeno do salto extra | Até 2 ms na mediana, já com a rede e as bases de dados incluídas | **Mantém-se.** O custo só do *gateway* não foi isolado, mas não pode ser maior do que este total |

**Porque é que o P1 ganha nestas condições:**

1. **Cabe todo num processo.** Uma consulta não sai da JVM nem da memória; no P2 passa pelo *gateway*, pelo serviço e pela base de dados.
2. **A carga não o satura.** O P1 gasta 57 % do seu CPU no pico.
3. **O que pesa no `p95` é o *login*,** e o bcrypt custa o mesmo nas duas arquiteturas. CQRS e MongoDB não lhe tocam.

**O que os microserviços compram, então, não é latência:** é *deployment* independente, falhas contidas num serviço ([disponibilidade](availability-experiments.md)) e poder aumentar só o serviço que satura. O preço são cerca de 6 vezes mais memória com 1 réplica e 10 vezes com 2.

**Melhorias propostas, por ordem de ganho esperado:**

1. **Escalar o `lms-authnusers`, e não o catálogo** (`#57`): é o único serviço cujo CPU sobe de forma relevante com a carga.
2. **Reduzir os *logins*,** com sessões que se renovam sem voltar a verificar a password. Não foi medido.
3. **Se o MongoDB sair, criar os índices de pesquisa no PostgreSQL.** Sem eles, a pesquisa fica seis vezes mais lenta.
