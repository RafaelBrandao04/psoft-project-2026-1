# A/B *Testing* do `lms-lendings`

**Autor:** Gonçalo Neto · **Issue:** [`#53`](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/53) (`ISSUE-24`) · **Critério:** ODSOFT `4.4` · **Campanha:** `C-REL-TEAM` do [protocolo de medição](../measurement/measurement-protocol.md)

A funcionalidade é a lista de **livros recomendados** a um leitor (`GET /api/lendings/recommendations`): três livros com exemplar livre que ele nunca requisitou. A pergunta é que ordem leva mais leitores a requisitar um deles.

| Variante | Ordem dos livros |
|---|---|
| **A** (controlo) | Os mais requisitados na biblioteca |
| **B** | Primeiro os géneros que o leitor mais requisitou, por ordem de popularidade; depois os restantes, como em A |

Só muda a ordem: os livros possíveis, o tamanho da lista e o código que os procura são os mesmos. Uma diferença no resultado não vem de outra alteração.

| Artefacto | Função |
|---|---|
| [`experiments/`](../../../services/lms-lendings/src/main/java/pt/psoft/g1/psoftg1/experiments/) | Execuções da experiência, atribuição, contagens e API de gestão |
| [`lendingmanagement/recommendations/`](../../../services/lms-lendings/src/main/java/pt/psoft/g1/psoftg1/lendingmanagement/recommendations/) | A funcionalidade e as duas variantes |
| [`experiment.sh`](../../../infra/release/ab-testing/experiment.sh) e [`ab_stats.py`](../../../infra/release/ab-testing/ab_stats.py) | Iniciar, decidir e parar num ambiente; estatística e recomendação |
| [`campaigns/rollout-release/ab-testing/`](../../../campaigns/rollout-release/ab-testing/) | `run-ab-test.sh` (uma execução medida) e resultados |

## 1. Mecanismo

```mermaid
flowchart LR
    P[Pedido de um leitor] --> R{Há execução<br/>em curso?}
    R -- não --> D[Variante decidida<br/>A por omissão]
    R -- sim --> S{Está na<br/>percentagem?}
    S -- não --> D
    S -- sim --> E{É elegível, ou<br/>já entrou?}
    E -- não --> D
    E -- sim --> H{Hash do leitor}
    H --> A[Grupo A]
    H --> B[Grupo B]
    A --> C[Conta a visualização]
    B --> C
    C -.-> L[Empréstimo de um<br/>livro mostrado = conversão]
```

**Atribuição.** O grupo sai de um SHA-256 do nome da experiência, do número da execução e do número do leitor. Quatro *bytes* decidem se participa e outros quatro decidem o grupo, por isso uma coisa não influencia a outra. O resultado é o mesmo em todas as réplicas, dispositivos e sessões, sem guardar nada nem falar com as outras réplicas. Como a execução entra no cálculo, cada uma volta a baralhar os leitores.

**Quem entra e quem fica de fora**

| Segmento | Recebe | Conta | Porquê |
|---|---|---|---|
| Leitor elegível, dentro da percentagem | A ou B, metade para cada | Sim | É a população do estudo |
| Leitor fora da percentagem | O que já recebia | Não | Limita o número de pessoas expostas |
| Leitor sem empréstimos | O que já recebia | Não | Sem histórico, B é igual a A: só diluía a diferença |
| Leitor que não pode requisitar (bloqueado, a encerrar ou sem inscrição ativa) | O que já recebia | Não | Não podia converter |
| Bibliotecário | O que já recebia | Não | Não é um leitor |

As exclusões avaliam-se antes de se saber o grupo, por isso tiram o mesmo tipo de leitor dos dois lados. Quem já entrou fica até ao fim, mesmo que deixe de ser elegível.

**Métricas**, por leitor e não por pedido, porque é o leitor que é sorteado:

| Métrica | Definição | Papel |
|---|---|---|
| Conversão | Requisitou um livro da última lista que viu, até 7 dias depois | Decide |
| Requisitou algum livro | Qualquer empréstimo depois da primeira visualização | Proteção: B não pode só trocar uns empréstimos por outros |
| Tempo de resposta | Mediana e p95 por grupo | Proteção |
| Visualizações | Pedidos por leitor | Utilização |

A conversão é um empréstimo real, registado no balcão pelo bibliotecário, e não um clique. A resposta não indica a variante, para não influenciar quem a recebe.

**Controlo sem *deployment*.** O estado está na base de dados e lê-se em cada pedido, como no [*kill switch*](dark-launch-kill-switch.md).

```bash
# Em Projeto_2/infra/release/ab-testing/
./experiment.sh production start 20 "B aumenta as requisições?"   # 20 % dos leitores: 10 % em A e 10 % em B
./experiment.sh production results                                # contagens, intervalos e recomendação
./experiment.sh production decide A "respostas erradas"           # paragem de emergência: todos em A
./experiment.sh production decide B "aprovado"                    # B para todos
./experiment.sh production status                                 # execuções, com autor e motivo
```

## 2. Regras de decisão

Fixadas antes da primeira execução e aplicadas pelo `ab_stats.py`, para não escolher a regra depois de ver o resultado.

1. **Divisão válida.** Se os tamanhos dos grupos forem improváveis numa divisão de 50/50 (qui-quadrado, p < 0,001), a execução é inválida e não se lê o resto.
2. **Amostra suficiente.** Cada grupo tem de ter os leitores necessários para detetar 15 pontos percentuais (pp) com 80 % de potência e 5 % de significância. Antes disso não se decide.
3. **B tem de se provar.** Só ganha se o intervalo de 95 % da diferença de conversão ficar todo acima de zero e se a percentagem de leitores que requisitam algum livro não descer. Nos outros casos fica A.

Os 15 pp são a menor diferença que justifica manter um segundo critério de ordenação. É um pressuposto nosso, sem validação do PO.

Antes do A/B faz-se um **A/A**: os dois grupos recebem A. Se aparecesse uma diferença, o defeito estava na experiência e não nos livros.

## 3. Resultados

Ensaios de 30/12/2026 no *staging* local (Swarm, 2 réplicas do `lms-lendings`). Cada execução regista 600 leitores sintéticos novos, inclui 80 % dos elegíveis e demora cerca de 4 min. Reproduzir: `./campaigns/rollout-release/ab-testing/run-ab-test.sh staging <aa|ab> <n>`.

| Execução | Leitores A / B | Conversão A | Conversão B | Diferença (IC 95 %) | p | Resultado |
|---|---:|---:|---:|---:|---:|---|
| [A/A r1](../../../campaigns/rollout-release/ab-testing/results/20261230-140720_aa-test_r1/statistics.txt) | 203 / 223 | 30,5 % | 32,3 % | +1,7 pp [−7,1; +10,5] | 0,70 | Sem diferença, como devia |
| [A/B r1](../../../campaigns/rollout-release/ab-testing/results/20261230-141134_ab-test_r1/statistics.txt) | 216 / 223 | 32,9 % | 52,5 % | +19,6 pp [+10,4; +28,4] | < 0,001 | B |
| [A/B r2](../../../campaigns/rollout-release/ab-testing/results/20261230-141556_ab-test_r2/statistics.txt) | 224 / 213 | 30,4 % | 44,6 % | +14,2 pp [+5,2; +23,0] | 0,002 | B |

Cada grupo precisava de 163 a 167 leitores e teve sempre mais de 200. A divisão foi compatível com 50/50 nas três (p de 0,33 a 0,74).

| Execução | Requisitou algum livro, A / B | Mediana A / B | p95 A / B | Falhas HTTP |
|---|---:|---:|---:|---:|
| A/A r1 | 37,4 % / 39,5 % | 16,6 / 16,7 ms | 30,1 / 33,0 ms | 0 de 3431 |
| A/B r1 | 38,9 % / 57,8 % | 15,3 / 15,4 ms | 24,6 / 25,4 ms | 0 de 3543 |
| A/B r2 | 38,8 % / 49,8 % | 16,6 / 17,5 ms | 29,6 / 32,4 ms | 0 de 3475 |

- **B não só redistribui.** Também subiu a percentagem de leitores que requisitam algum livro.
- **B não é mais lenta** de forma relevante. Participar na experiência custa cerca de 3 ms, em A e em B, por causa do registo da visualização.
- **Utilização.** Três visualizações por leitor, fixadas pelo ensaio: esta métrica não compara as variantes.

**O ganho vem todo de um género.** A lista A já mostrava livros infantis e de informática, os mais populares, mas nunca fantasia.

| Género preferido | Conversão A → B, r1 | Conversão A → B, r2 |
|---|---:|---:|
| Fantasia | 7 de 82 → 59 de 93 | 8 de 90 → 38 de 85 |
| Infantil | 37 de 64 → 37 de 68 | 33 de 65 → 31 de 68 |
| Informação | 25 de 50 → 18 de 38 | 26 de 45 → 21 de 40 |
| Thriller | 2 de 20 → 3 de 24 | 1 de 24 → 5 de 20 |

Em *Thriller* só há um livro, que esses leitores já tinham requisitado: B não tinha mais nada para mostrar. Esta divisão foi feita depois de ver os dados. Explica a diferença, mas não serve para decidir por género.

**Verificação da atribuição.** Passaram as 91 verificações das três execuções, com o grupo e as listas recalculados fora do serviço ([`ab_checks.py`](../../../campaigns/rollout-release/ab-testing/ab_checks.py)):

| Verificação | Resultado |
|---|---|
| Leitores no grupo errado | 0 de 1302 |
| Leitores de fora da percentagem que foram contados | 0 de 352 |
| Leitores sem histórico que foram contados | 0 de 146 |
| Visualizações, empréstimos e conversões registados iguais ao que cada leitor fez | 1302 de 1302 |
| Amostra de cada segmento recebe a lista certa, igual nas duas réplicas | Todas |
| Depois da decisão, todos recebem a variante escolhida e nada mais é contado | Sim |

Os leitores que não podem requisitar só estão cobertos pelos testes de integração.

Antes destas houve duas execuções de preparação, com 60 e 100 leitores, para corrigir os *scripts*. Não têm resultados arquivados; por isso, na base de dados, estas são as execuções 3 a 5.

## 4. Decisão

**No ensaio, B.** Cumpriu as três regras nas duas execuções, sem piorar as métricas de proteção.

**Em produção, ainda não.** Os leitores são simulados: foi a campanha que definiu que quem vê um livro do género preferido requisita-o em 50 % dos casos, e em 10 % quando não vê. A vantagem de B resulta em parte dessa escolha. O ensaio prova que o mecanismo atribui, mede e decide bem; não prova que os leitores reais preferem B.

O passo seguinte seria iniciar com 20 % dos leitores elegíveis, manter pelo menos quatro semanas e só decidir com cerca de 170 leitores em cada grupo. Até lá, todos recebem A. Se B ganhar, o alargamento faz-se por etapas, como no [*release* gradual](gradual-release.md).

## 5. Enviesamentos e limites

| Problema | O que se fez | O que fica por resolver |
|---|---|---|
| **Amostra pequena** | Tamanho calculado antes; sem ele não há decisão | Os intervalos são largos. Na r2 o ganho pode ser só de 5 pp, abaixo dos 15 que considerámos relevantes: a regra exige que B seja melhor, não que o seja em 15 pp |
| **Espreitar os resultados** e parar quando convém | Regra única, aplicada só com a amostra completa | Nada impede alguém de decidir mais cedo pela API. Um teste sequencial permitiria olhar antes sem errar mais |
| **Novidade** | — | Cada ensaio dura um minuto. Em produção, uma lista diferente pode atrair só por ser nova: é preciso comparar as primeiras semanas com as últimas |
| **Distribuição desigual** | Sorteio por leitor e verificação da divisão | Sorteio não garante géneros iguais nos dois grupos: na A/B r1 havia 50 leitores de informática em A e 38 em B. Sortear dentro de cada género reduzia o ruído |
| **Leitores excluídos** | Exclusão igual nos dois grupos, antes de saber a variante | A conclusão só vale para quem já tem histórico. Nada diz sobre leitores novos |
| **Os grupos influenciam-se** | 8 exemplares por livro, para o stock não faltar | Os empréstimos de B contam para a popularidade que A mostra. No ensaio a ordem dos três primeiros não chegou a mudar de género; em meses podia aproximar A de B. Congelar a popularidade durante a execução resolvia |
| **Bolha** | — | B mostra mais do mesmo género. A conversão sobe, mas a variedade do que se lê pode descer, e isso não se mede |
| **Conversão atribuída a mais** | Só conta um livro da última lista, até 7 dias depois | O leitor podia requisitá-lo de qualquer forma. Afeta A e B, por isso a diferença resiste melhor do que os valores absolutos |
| **Fim da execução** | Igual nos dois grupos | Quem entrou no último dia teve menos tempo para converter |

**Riscos da exposição**
- **B pior do que A.** A percentagem limita quantos são afetados e `decide A` repõe todos sem *deployment*.
- **Falha no registo da experiência.** O leitor recebe a lista na mesma e o erro fica nas métricas (`experiment_errors_total`). Sem base de dados, a rota falha, como o resto do serviço.
- **Dados pessoais.** Guarda-se o número do leitor, o que viu e o que requisitou. Falta apagar estes registos depois da decisão; antes de usar em produção deve definir-se um prazo.
- **Código temporário.** Tomada a decisão, deve retirar-se a variante perdedora e a experiência.

**Outras alternativas.** O [beta](beta-release.md) e o [gradual](gradual-release.md) dizem se a funcionalidade é segura, mas não têm um grupo comparável que mostre se é melhor. Um *bandit*, que envia mais leitores para a variante que vai ganhando, perde menos conversões; em troca, dificulta o intervalo de confiança, e aqui o objetivo era uma decisão explicável.

**Limites do ensaio.** Um só nó, dez livros e leitores que agem todos segundo a mesma regra, por isso com menos variação do que pessoas. Falta repetir no servidor real da [`#45`](../provisioning/remote-and-rollback.md).
