# Ensaio da defesa ARQSOFT

**Para:** Daniel, Rafael e Gonçalo · **Issue:** [`#58`](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/58) (`ISSUE-29`) · **Duração:** cerca de 1 h 15 min · **Ver também:** [ensaio de ODSOFT](ensaio-defesa-odsoft.md)

A grelha avalia cada um pelo que demonstra. O nível 5 pede análise crítica: dizer o que se decidiu, com que alternativa se comparou, o que os dados mostraram e em que condições deixa de ser verdade. O ensaio serve para confirmar que cada um o faz **sem ajuda dos outros**.

## 1. Preparar a máquina (30 min antes)

Os comandos correm em Git Bash, a partir de `Projeto_2/`.

| Passo | Comando | Esperado |
|---|---|---|
| Libertar memória | Fechar o IDE e emuladores, e desligar a produção (abaixo) | O *staging* completo ocupa cerca de 4,5 GB |
| Ligar o *staging* | `infra/environments/environment.sh up staging` | Todos os serviços com as réplicas completas |
| Verificar | `infra/environments/verify.sh staging` | `0 checks failed` |
| Ensaiar uma Saga | `python infra/environments/saga-demo.py staging rf1` | Última linha: `consistent: every service applied it` |
| Abrir os separadores | [Índice e matriz](../ARQSOFT/arqsoft-documentation.md#4-matriz-de-rastreabilidade), [vistas](../ARQSOFT/system-to-be/architectural-views.md), [revisão das decisões](../ARQSOFT/evaluation/add-review.md) | — |

No PC onde corre a produção, o *staging* usa as mesmas imagens, e só cabe com ela desligada (os dados ficam):

```bash
img() { docker service inspect "lms-production_$1" --format '{{.Spec.TaskTemplate.ContainerSpec.Image}}'; }
export BOOKS_IMAGE="$(img books-command)" AUTHNUSERS_IMAGE="$(img authnusers)"
export READERS_IMAGE="$(img readers)" LENDINGS_IMAGE="$(img lendings)"
infra/environments/environment.sh down production
# No fim, na mesma janela:
infra/environments/environment.sh down staging
READERS_REPLICAS=0 LENDINGS_REPLICAS=0 infra/environments/environment.sh up production
```

Nos outros PC, sem estas variáveis, usam-se as imagens construídas localmente.

Com pouca memória, usar `development` em vez de `staging`: uma réplica de cada serviço, cerca de 3 GB.

## 2. Demonstrações

15 min por pessoa: 10 a mostrar, 5 a responder. Cada um começa pela **sua linha da matriz** e segue-a até à evidência: requisito, alternativas, decisão, diagrama, código, medição.

### A Saga de cada um, ao vivo

O [`saga-demo.py`](../../infra/environments/saga-demo.py) faz o pedido pelo *gateway* e mostra o estado na BD de cada serviço, a cada mudança. Cria os seus próprios dados, por isso pode repetir-se.

| Quem | Comando (depois de `python infra/environments/saga-demo.py staging`) | Duração | O que se deve ver |
|---|---|---|---|
| Rafael | `rf1` | 10 s | `202`, e o livro, o catálogo no MongoDB e o leitor passam para `Fantasia` |
| Daniel | `rf2` e `rf2 --refuse` | 20 s | Encerrado nos três serviços; com um empréstimo ativo, `REJECTED` e tudo como estava |
| Gonçalo | `rf3` | 10 s | Empréstimo, exemplar e leitor mudam em paralelo |
| Quem for perguntado | `rf1`, `rf2` ou `rf3` com `--timeout` | 2 min | Um participante parado: `CANCELLED` aos 60 s. Quando volta, trata o pedido atrasado e desfá-lo |

O `--timeout` demora: começar a falar do desenho enquanto corre.

### Rafael

| Critério | Mostrar | Duração | O que dizer |
|---|---|---|---|
| 1.1, 1.3 | [Ordem da migração](../ARQSOFT/system-to-be/ADD/add-iteracao-1-perf-apiled.md) e a `ALT_TM03` | 2 min | Mudou-se de serviço mudando rotas; nenhuma rota de negócio depende já do monólito |
| 1.2 | `ALT_TM01`, `VA_N2` e `VA_N3_BooksCommand` | 2 min | Porque se separaram leituras e escritas, e o que isso custa |
| 2.1 | [`CatalogProjection`](../../services/lms-books/src/main/java/pt/psoft/g1/psoftg1/catalogquery/projection/CatalogProjection.java) | 1 min | A versão do agregado trata repetições e ordem trocada |
| 2.4 | [Disponibilidade](../ARQSOFT/evaluation/availability-experiments.md): 30 execuções | 3 min | Nenhuma escrita confirmada perdida; a réplica volta em 30 a 36 s, acima do limite |

### Daniel

| Critério | Mostrar | Duração | O que dizer |
|---|---|---|---|
| 1.1, 1.2 | [Propagação de falhas](../ARQSOFT/system-to-be/ADD/add-iteracao-2-avail-compat.md) e a `ALT_TM04` | 2 min | O que parava tudo no monólito e agora fica contido |
| 1.3, 2.1 | [`OutboxRelay`](../../services/lms-readers/src/main/java/pt/psoft/g1/psoftg1/shared/outbox/OutboxRelay.java) e o `VA_N2_EventFlow` | 2 min | Evento e dados na mesma transação; entrega repetida, tratada por idempotência |
| 2.3 | [Contratos](../ODSOFT/pipelines/cdc-contracts.md) e a [recusa real](../ODSOFT/pipelines/promotion.md) do `lms-books-cd` #6 | 2 min | Quem consome define o contrato; o fornecedor é atualizado primeiro |
| 2.4 | [P1 contra P2](../ARQSOFT/evaluation/performance-experiments.md) | 3 min | O P2 não é mais rápido. Dizer primeiro o resultado, depois as causas |

### Gonçalo

| Critério | Mostrar | Duração | O que dizer |
|---|---|---|---|
| 1.1 | [Cenários e pressupostos](../ARQSOFT/system-to-be/quality-scenarios.md) | 2 min | Os valores são do grupo, porque não há respostas do PO |
| 1.2, 1.3 | `ALT_TM07` e `ALT_TM09` | 2 min | Coreografia em vez de orquestração, e quando se mudava |
| 2.1 | [`BookCopyLossService`](../../services/lms-lendings/src/main/java/pt/psoft/g1/psoftg1/lendingmanagement/services/BookCopyLossService.java) | 1 min | Só fecha com as duas confirmações; o prazo compensa |
| 2.4 | [Elasticidade](../ARQSOFT/evaluation/elasticity-experiments.md) e a [decisão revista](../ARQSOFT/evaluation/add-review.md#21-tm-07--escala-horizontal-por-serviço) | 3 min | Escala só o gargalo, mas tarde: 109 a 200 s para um objetivo de 60 s |

## 3. Perguntas prováveis

Responder em menos de 1 min, com um número e uma limitação.

**Rafael**

| Pergunta | Ideia da resposta |
|---|---|
| O P2 devia ser 25 % melhor. É? | Não: mesmo débito e `p95` de 117 ms contra 86 ms. A 60 pedidos/s nada satura, e cada pedido atravessa mais rede. Não medimos a capacidade máxima |
| Então porque mantêm o CQRS? | Isola: no pico, a escrita abranda 1,1×, e no P1 abranda 2,3×. Com o MongoDB em baixo, continua-se a criar livros |
| E o MongoDB? | Com 5 000 livros empata com o PostgreSQL com os mesmos índices (1,87 e 1,72 ms). Trocar agora não traz ganho medido; num projeto novo começava pelo PostgreSQL |
| O que vê um cliente logo a seguir a criar um livro? | Pode receber `404` durante cerca de 0,4 s. A resposta `201` já traz o livro |
| Os clientes do P1 notaram a mudança? | 47 pedidos da coleção do P1, nenhum teste falhado. Apanhámos uma data mal formatada, que os contratos não viam |
| O que acontece se o MongoDB perder os dados? | O modelo reconstrói-se a partir do PostgreSQL. Entretanto, alguns livros dão `404` |

**Daniel**

| Pergunta | Ideia da resposta |
|---|---|
| Porquê Outbox e não publicar logo no RabbitMQ? | No código fornecido, com o *broker* em baixo, cada pedido ficava preso à espera e o serviço parava. Com a Outbox, as escritas continuam e nenhum evento se perde. O preço é um pequeno atraso |
| A Outbox garante "exatamente uma vez"? | Não: pelo menos uma vez. Quem consome ignora repetições |
| O contrato passa e o sistema falha. Como? | O contrato só cobre os campos que alguém usa, e não o comportamento nem a ordem dos eventos |
| Porque chama o `lms-readers` o `lms-authnusers` por HTTP? | Para responder logo se o *username* já existe e não deixar a *password* na Outbox nem no *broker*. O preço: com as contas em baixo, não há registos novos (`503`) |
| Um canal de notificação avaria. E os outros? | São entregues, mas até 43 s tarde, porque partilham o consumidor. A proposta é uma fila por canal |
| Quanto custa em recursos? | 6 a 10 vezes mais memória do que o P1 |

**Gonçalo**

| Pergunta | Ideia da resposta |
|---|---|
| Se escala tarde, para que serve? | Para subidas de vários minutos. Num pico de 15 min, reagir em 165 s gasta 18 % dele |
| Não bastavam 2 réplicas fixas? | Para a procura prevista, sim: serviram 160 pedidos/s, quatro vezes o `Y` assumido. A 180 saturaram em 2 de 3 repetições |
| Porquê coreografia? | Três serviços e nenhum passo condicional. Com mais de quatro, mudávamos para orquestração |
| O que acontece se a compensação falhar? | Vai para a DLQ e fica incoerente até ser reenviada à mão. Há um *script* que avisa, mas ainda não corre em permanência |
| Porquê RabbitMQ e não Kafka? | O volume é baixo. O Kafka dava ordem por partição; resolvemo-la com versões |
| Há isolamento entre Sagas? | Não total: durante segundos, ou até ao prazo, vê-se um estado intermédio, como `PENDING_CLOSURE` |

**Qualquer um dos três**

| Pergunta | Ideia da resposta |
|---|---|
| Valeu a pena sair do monólito? | Pela disponibilidade e pela evolução separada, sim. Pela rapidez, não. Para esta carga, sem esses requisitos, o monólito chegava |
| Que decisão mudavam hoje? | Cada um diz a sua: PostgreSQL nas leituras, uma fila por canal, limite aos *logins* em espera |
| Os valores dos cenários são de quem? | [Pressupostos do grupo](../ARQSOFT/system-to-be/quality-scenarios.md). Não mudámos metas depois de medir, salvo uma condição identificada |
| Até onde se podem generalizar os resultados? | Um só computador, com o gerador de carga ao lado. Servem para comparar, não para dimensionar |
| E a segurança? | Falta HTTPS: o *login* passa em claro até ao *gateway*. Não se punha assim num servidor |
| Usaram IA? | Dizer onde e como se validou. A grelha permite, mas cada um responde pelo que apresenta |

## 4. Registo do ensaio

Quem ouve marca; quem apresenta corrige antes da defesa.

| | Seguiu a sua linha da matriz | Mostrou a Saga sozinho | Dentro do tempo | Disse uma limitação por decisão | A corrigir |
|---|---|---|---|---|---|
| Daniel | ☐ | ☐ | ☐ | ☐ | |
| Rafael | ☐ | ☐ | ☐ | ☐ | |
| Gonçalo | ☐ | ☐ | ☐ | ☐ | |

**Data do ensaio:** por marcar.
