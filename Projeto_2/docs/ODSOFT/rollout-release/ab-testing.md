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

### 3.1 Campanha oficial

Execuções de 31/12/2026, com o protocolo `v1.0-frozen` e 3 repetições de cada teste, no *staging* local (Swarm, 2 réplicas do `lms-lendings`). Cada execução regista 600 leitores sintéticos novos, inclui 80 % dos elegíveis e demora cerca de 3 min. Reproduzir: `./campaigns/rollout-release/ab-testing/run-ab-test.sh staging <aa|ab> <n>`.

| Execução | Leitores A / B | Conversão A | Conversão B | Diferença (IC 95 %) | p | Resultado |
|---|---:|---:|---:|---:|---:|---|
| [A/A r1](../../../campaigns/rollout-release/ab-testing/results/20261231-152823_aa-test_r1/statistics.txt) | 209 / 215 | 28,2 % | 25,6 % | −2,6 pp [−11,0; +5,8] | 0,54 | Sem diferença, como devia |
| [A/A r2](../../../campaigns/rollout-release/ab-testing/results/20261231-153448_aa-test_r2/statistics.txt) | 233 / 191 | 29,6 % | 25,1 % | −4,5 pp [−12,8; +4,1] | 0,30 | Sem diferença, como devia |
| [A/A r3](../../../campaigns/rollout-release/ab-testing/results/20261231-154053_aa-test_r3/statistics.txt) | 213 / 206 | 31,9 % | 24,3 % | −7,7 pp [−16,1; +1,0] | 0,08 | Sem diferença, como devia |
| [A/B r1](../../../campaigns/rollout-release/ab-testing/results/20261231-153125_ab-test_r1/statistics.txt) | 213 / 205 | 31,0 % | 43,9 % | +12,9 pp [+3,6; +21,9] | 0,006 | B |
| [A/B r2](../../../campaigns/rollout-release/ab-testing/results/20261231-153745_ab-test_r2/statistics.txt) | 206 / 234 | 27,2 % | 49,1 % | +22,0 pp [+12,9; +30,5] | < 0,001 | B |
| [A/B r3](../../../campaigns/rollout-release/ab-testing/results/20261231-154346_ab-test_r3/statistics.txt) | 201 / 228 | 34,3 % | 46,9 % | +12,6 pp [+3,3; +21,6] | 0,008 | B |

Cada grupo precisava de 157 a 169 leitores e teve sempre mais de 190. A divisão foi compatível com 50/50 nas seis (p de 0,04 a 0,77; só é inválida abaixo de 0,001).

| Execução | Requisitou algum livro, A / B | Mediana A / B | p95 A / B | Falhas HTTP |
|---|---:|---:|---:|---:|
| A/A r1 | 33,0 % / 34,4 % | 28,9 / 29,5 ms | 53,9 / 53,1 ms | 0 de 3399 |
| A/A r2 | 38,2 % / 33,5 % | 30,3 / 29,2 ms | 48,0 / 47,2 ms | 0 de 3437 |
| A/A r3 | 38,5 % / 34,0 % | 32,3 / 32,6 ms | 53,1 / 52,3 ms | 0 de 3423 |
| A/B r1 | 40,8 % / 47,8 % | 34,5 / 33,9 ms | 89,5 / 61,6 ms | 0 de 3473 |
| A/B r2 | 35,4 % / 53,8 % | 29,2 / 29,4 ms | 48,8 / 50,8 ms | 0 de 3493 |
| A/B r3 | 42,3 % / 53,5 % | 32,8 / 32,3 ms | 50,9 / 50,3 ms | 0 de 3517 |

- **B não só redistribui.** A percentagem de leitores que requisitam algum livro nunca desceu. Subiu de forma clara na r2 e na r3; na r1 a subida (+7,0 pp) pode ser acaso.
- **B não é mais lenta.** As medianas dos dois grupos diferem no máximo 1,1 ms. Participar na experiência custa entre 1 e 6 ms, em A e em B, por causa do registo da visualização.
- **Utilização.** Três visualizações por leitor, fixadas pelo ensaio: esta métrica não compara as variantes.

**O ganho vem de um género.** A lista A já mostrava livros infantis e de informática, os mais populares, mas nunca fantasia.

| Género preferido | Conversão A → B, r1 | r2 | r3 |
|---|---:|---:|---:|
| Fantasia | 8 de 85 → 39 de 84 | 9 de 77 → 50 de 101 | 7 de 76 → 47 de 90 |
| Infantil | 38 de 65 → 33 de 62 | 22 de 60 → 38 de 69 | 36 de 68 → 31 de 62 |
| Informação | 19 de 43 → 16 de 37 | 23 de 45 → 23 de 42 | 24 de 39 → 25 de 48 |
| Thriller | 1 de 20 → 2 de 22 | 2 de 24 → 4 de 22 | 2 de 18 → 4 de 28 |

Nas três execuções juntas, a fantasia passou de 10 para 49 % de conversão; os outros géneros ficaram iguais (44 e 45 %). Em *Thriller* só há um livro, que esses leitores já tinham requisitado: B não tinha mais nada para mostrar. Esta divisão foi feita depois de ver os dados. Explica a diferença, mas não serve para decidir por género.

**Os A/A são mesmo iguais?** Cada um passa, mas nos três o grupo B ficou abaixo. Juntos dão −4,9 pp, no limite da significância (p = 0,05). Lemos isto como acaso, por três razões:
- as listas dos dois grupos eram iguais, confirmadas fora do serviço em amostras de cada segmento;
- no ensaio de 30/12 a diferença foi de +1,7 pp, com o mesmo mecanismo;
- nos A/B, entre os leitores que viram um livro do género preferido, os dois grupos converteram o mesmo (50,6 e 50,8 %).

Se houvesse um desvio, seria contra B, e por isso não explicaria a sua vantagem. Esta análise também foi feita depois de ver os dados.

**Verificação da atribuição.** Passaram as 174 verificações das seis execuções, com o grupo e as listas recalculados fora do serviço ([`ab_checks.py`](../../../campaigns/rollout-release/ab-testing/ab_checks.py)):

| Verificação | Resultado |
|---|---|
| Leitores no grupo errado | 0 de 2554 |
| Leitores de fora da percentagem que foram contados | 0 de 747 |
| Leitores sem histórico que foram contados | 0 de 299 |
| Visualizações, empréstimos e conversões registados iguais ao que cada leitor fez | 2554 de 2554 |
| Amostra de cada segmento recebe a lista certa, igual nas duas réplicas | Todas |
| Depois da decisão, todos recebem a variante escolhida e nada mais é contado | Sim |

Os leitores que não podem requisitar só estão cobertos pelos testes de integração.

**Execuções excluídas.** A campanha foi repetida desde o início. Na primeira tentativa, outras aplicações abertas na máquina deixaram o *staging* sem CPU, o RabbitMQ não respondeu ao *health check* e o Swarm reiniciou-o. Um A/A tinha terminado sem diferença (−0,2 pp, p = 0,96), um A/B falhou ao registar os leitores e outro A/A foi parado. Nenhuma entra nas contas, para todas terem as mesmas condições. Na base de dados, a execução 6 é esse A/A e as oficiais são a 7 a 12.

**Preparação.** Retirou-se da cópia de livros do `lms-lendings` o livro de teste das campanhas de carga, sem exemplares nem empréstimos, para usar os mesmos dez livros do ensaio. Foi reposto no fim.

### 3.2 Ensaio preliminar

Feito a 30/12/2026, com 600 leitores por execução. Não entra nas contas da secção 3.1.

| Execução | Leitores A / B | Conversão A | Conversão B | Diferença (IC 95 %) | p | Resultado |
|---|---:|---:|---:|---:|---:|---|
| [A/A r1](../../../campaigns/rollout-release/ab-testing/results/20261230-140720_aa-test_r1/statistics.txt) | 203 / 223 | 30,5 % | 32,3 % | +1,7 pp [−7,1; +10,5] | 0,70 | Sem diferença, como devia |
| [A/B r1](../../../campaigns/rollout-release/ab-testing/results/20261230-141134_ab-test_r1/statistics.txt) | 216 / 223 | 32,9 % | 52,5 % | +19,6 pp [+10,4; +28,4] | < 0,001 | B |
| [A/B r2](../../../campaigns/rollout-release/ab-testing/results/20261230-141556_ab-test_r2/statistics.txt) | 224 / 213 | 30,4 % | 44,6 % | +14,2 pp [+5,2; +23,0] | 0,002 | B |

As conclusões são as mesmas. Os tempos de resposta foram menores (medianas de 15 a 18 ms), com outras condições na máquina, e por isso não se comparam com os oficiais.

## 4. Decisão

**No ensaio, B.** Cumpriu as três regras nas três execuções oficiais e nas duas do ensaio, sem piorar as métricas de proteção.

**Em produção, ainda não.** Os leitores são simulados: foi a campanha que definiu que quem vê um livro do género preferido requisita-o em 50 % dos casos, e em 10 % quando não vê. A vantagem de B resulta em parte dessa escolha. O ensaio prova que o mecanismo atribui, mede e decide bem; não prova que os leitores reais preferem B.

O passo seguinte seria iniciar com 20 % dos leitores elegíveis, manter pelo menos quatro semanas e só decidir com cerca de 170 leitores em cada grupo. Até lá, todos recebem A. Se B ganhar, o alargamento faz-se por etapas, como no [*release* gradual](gradual-release.md).

## 5. Enviesamentos e limites

| Problema | O que se fez | O que fica por resolver |
|---|---|---|
| **Amostra pequena** | Tamanho calculado antes; sem ele não há decisão | Os intervalos são largos. Na r1 e na r3 o ganho pode ser só de 3 pp, abaixo dos 15 que considerámos relevantes: a regra exige que B seja melhor, não que o seja em 15 pp |
| **Espreitar os resultados** e parar quando convém | Regra única, aplicada só com a amostra completa | Nada impede alguém de decidir mais cedo pela API. Um teste sequencial permitiria olhar antes sem errar mais |
| **Novidade** | — | Cada ensaio dura um minuto. Em produção, uma lista diferente pode atrair só por ser nova: é preciso comparar as primeiras semanas com as últimas |
| **Distribuição desigual** | Sorteio por leitor e verificação da divisão | Sorteio não garante géneros iguais nos dois grupos: na A/B r2 havia 77 leitores de fantasia em A e 101 em B. Sortear dentro de cada género reduzia o ruído |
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
