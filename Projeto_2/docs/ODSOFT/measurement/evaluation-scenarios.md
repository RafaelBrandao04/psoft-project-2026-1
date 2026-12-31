# Cenários de avaliação operacional

**Autor:** Gonçalo Neto · **Issue:** [`#31`](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/31) (`ISSUE-02`) · **Requisitos:** NFR 1, 2, 3, 6 e 7 · **Data:** 30/12/2026

O que se avalia na operação do sistema, em que condições e com que critério. O modo de medir está no [protocolo](measurement-protocol.md).

O [`C1`](../../enunciado/C1%20Objectives%20and%20responsibilities.pdf) pede que estes cenários sejam obtidos junto do *Product Owner*. **Não há respostas registadas**: os limites são pressupostos do grupo. As perguntas e a razão de cada valor estão em [requisitos do PO](../../ARQSOFT/system-to-be/quality-scenarios.md).

## 1. Cenários

| ID | Situação | Critério de aceitação | Requisito | Campanha |
|---|---|---|---|---|
| **OP-LOAD-01** | Carga normal: 20 pedidos/s | p95 ≤ 300 ms, p99 ≤ 600 ms, erros < 1 % | NFR 1 | `C-LOAD-STG` (`#54`) |
| **OP-LOAD-02** | Pico acima de `Y` = 40: 60 pedidos/s | Comparar com o P1 no mesmo *hardware*. Referência: 25 % melhor em débito ou p95. Abaixo disso, explicar a causa | NFR 1 | `C-LOAD-P1`, `C-LOAD-STG` (`#54`) |
| **OP-SCALE-01** | Mais réplicas no gargalo, com a mesma carga | Medição antes e depois; réplicas novas todas saudáveis | NFR 1, 2 | `C-SCALE` (`#57`) |
| **OP-ELAST-01** | A procura sobe até saturar e volta ao normal | Réplicas novas saudáveis ≤ 60 s; de volta a 2 réplicas ≤ 120 s; CPU e memória libertadas | NFR 2 | `C-ELAST` (`#55`) |
| **OP-ELAST-02** | Procura que as réplicas existentes servem | 0 mudanças de escala | NFR 2 | `C-ELAST` (`#55`) |
| **OP-UPD-01** | Atualização com uma versão boa, com tráfego | 0 erros `5xx` ou de transporte | NFR 3, 7 | `C-ROLLOUT-REL`, `C-REL-TEAM` (`#48`–`#50`) |
| **OP-UPD-02** | Atualização com uma versão que falha | Volta sozinha à versão anterior, que nunca deixa de responder. Os pedidos falhados são registados e explicados | NFR 6 | `C-AVAIL`, `C-REL-TEAM` (`#45`, `#49`, `#50`, `#56`) |
| **OP-FAIL-01** | Uma de duas réplicas pára | Erros ≤ 1 %; réplica recuperada ≤ 30 s | NFR 7 | `C-AVAIL` (`#56`) |
| **OP-FAIL-02** | O RabbitMQ pára até 60 s | 0 eventos perdidos; entregues ≤ 15 s depois de voltar | NFR 7 | `C-AVAIL` (`#56`) |
| **OP-FAIL-03** | O MongoDB do catálogo reinicia ou perde os dados | Só as consultas do catálogo falham, com `503`. Reconstrução sozinha ≤ 15 s depois do pedido, com o catálogo de referência | NFR 7 | `C-AVAIL` (`#56`) |
| **OP-REL-01** | Expor ou retirar uma funcionalidade | Sem novo *deployment*; quem está fora da audiência não a vê; 0 erros `5xx` ou de transporte | NFR 3 | `C-ROLLOUT-REL`, `C-REL-TEAM` (`#50`–`#53`) |

## 2. O que é negócio, experiência e implementação

| Tipo | Valores | Quem os pode mudar |
|---|---|---|
| Expectativa de negócio | `Y`, tempos de resposta, taxas de erro, falhas a suportar, picos raros | O PO |
| Condição experimental | Taxas dos ensaios (20, 60 e a de saturação), durações, repetições, *dataset*, proporção de operações, máquina | O protocolo |
| Escolha de implementação | Número de réplicas, política de escala e de *rollback*, limites de CPU e memória | Quem desenvolve e opera |

## 3. Condições fixadas

| Condição | Valor | Razão |
|---|---|---|
| Pico dos ensaios | 60 pedidos/s | 1,5 × `Y`: claramente acima do limiar, e não em cima dele |
| Proporção de operações | 90 % consultas, 10 % *login* e escritas | Pressuposto P2. Os pesos por operação estão no [protocolo](measurement-protocol.md#42-dataset-e-operações-representativas-experimental) |
| Carga para a elasticidade | A menor taxa que ultrapassa um limiar da política, encontrada antes da campanha e registada nela | A 60 pedidos/s, duas réplicas chegaram no ensaio preliminar: o sistema não escalou, e bem (OP-ELAST-02). Para ver a subida é preciso saturar. Os [ensaios da `#57`](scaling-scripts.md#4-resultados-c-scale) usaram 140 pedidos/s; na [`#55`](elasticity-campaign.md), foram precisos 180 para passar os dois limiares |
| Local das campanhas | *Staging* em Swarm, numa só máquina, sempre a mesma para tudo o que se compara. É local enquanto não houver servidor real (`#45`) | A comparação só vale no mesmo *hardware*. Se o servidor ficar disponível, repetem-se nele as campanhas completas, sem misturar resultados |
| Mínimo de réplicas | 2 por serviço em *staging* e produção | Enunciado |

**Limite principal.** Com tudo na mesma máquina, incluindo o gerador de carga, acrescentar réplicas também tira CPU às outras. Os resultados comparam configurações; não dizem quanto aguentaria um servidor de produção.

## 4. Funcionalidades usadas em cada estratégia

| Estratégia | Serviço | O que muda | Responsável |
|---|---|---|---|
| *Blue/Green* | `lms-authnusers` | Versão da imagem | Daniel (`#48`) |
| *Canary* | `lms-books` | Versão da imagem | Rafael (`#49`) |
| *Rolling update* | `lms-lendings` | Versão da imagem | Gonçalo (`#50`) |
| *Dark launch* e *kill switch* | `lms-lendings` | Elegibilidade para empréstimo | Gonçalo (`#50`) |
| Beta | `lms-books` | Livros relacionados | Rafael (`#51`) |
| *Release* gradual | `lms-authnusers` | Perfil alargado em `GET /api/users/me` | Daniel (`#52`) |
| A/B | `lms-lendings` | Ordem dos livros recomendados a cada leitor | Gonçalo (`#53`) |
