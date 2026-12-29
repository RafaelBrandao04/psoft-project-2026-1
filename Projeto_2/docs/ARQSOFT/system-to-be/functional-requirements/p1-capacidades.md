# Capacidades do P1 preservadas

O enunciado pede para evoluir o LMS *"while preserving existing functionality and configurability"*. Este documento mostra onde está cada capacidade do P1 nos microserviços e o que mudou. As decisões originais estão nos documentos do P1: [táticas](../../../../../Projeto_1/docs/ARQSOFT/system-to-be/architectural-tactics.md), [padrões](../../../../../Projeto_1/docs/ARQSOFT/system-to-be/architectural-patterns.md) e [alternativas](../../../../../Projeto_1/docs/ARQSOFT/system-to-be/design-alternatives-and-rationale.md).

## 1. Onde está cada uma

| Capacidade do P1 | Serviço | Configuração | Testes |
|---|---|---|---|
| Fontes bibliográficas (Google Books, Open Library, CrossRef) | `lms-books` *command* | Fontes e ordem em *setup time* | Adaptadores e `BookExternalInfoIT` |
| Notificações a leitores (email, SMS, webhook) | `lms-readers` | Canais em *setup time* (`NOTIFICATION_CHANNELS`) | `*NotificationSenderTest`, `NotificationConfigTest`, `LendingNotificationEventConsumerTest` |
| Políticas de empréstimo (STANDARD, ADAPTIVE e dinâmicas) | `lms-lendings` | Valores iniciais em *setup time* (`LENDING_*`), alteráveis em execução | `ChangedLendingPolicyTest`, `DynamicLendingPolicyTest`, `LMSLendingsIntegrationIT` |
| Estatísticas de livros, autores e géneros; sugestões ao leitor | `lms-books` *query* | `suggestionsLimitPerGenre` | `LibraryStatisticsIT` |
| Top de leitores | `lms-readers` | — | `ReaderLendingQueriesIT` |

Os *paths*, os *roles* e o formato das respostas são os do P1. O único *endpoint* do P1 sem equivalente é `GET /info`, com dados da aplicação, substituído pelo `/actuator/info` de cada serviço.

## 2. Estatísticas e sugestões

No P1 eram *joins* sobre as tabelas de empréstimos (gargalo B2). Agora são respondidas pelo lado *query* a partir de cópias mantidas por eventos:

| Coleção MongoDB | Conteúdo | Alimentada por |
|---|---|---|
| `lending_facts` | Um documento por empréstimo: livro, dia de início e dia de devolução | `LendingCreated`, `LendingReturned`, `LendingHistorySnapshot` |
| `reader_interests` | Géneros de interesse de cada leitor | `ReaderRegistered`, `ReaderUpdated`, `GenreConsolidated` |

- **Um documento por empréstimo, e não contadores:** um contador não distingue um evento repetido de um empréstimo novo. O custo é agrupar os empréstimos em cada pedido, já sem *joins* e fora da BD onde se escreve; continua a crescer com o histórico.
- **Histórico:** os eventos só trazem o que acontece depois de o serviço existir. Enquanto não recebe o histórico completo, o lado *query* publica `LibrarySnapshotRequested` de 5 em 5 min; também o faz depois de uma falha do MongoDB. O `lms-lendings` responde com o histórico em páginas de 100 e o `lms-readers` com todos os leitores.
- **RF1:** o género vem do livro no momento da consulta, por isso um género consolidado passa a contar com o nome novo sem reescrever empréstimos.
- **Fila própria** (`lms.books.query.activity.queue`): durante uma atualização, as réplicas da versão anterior ainda consomem a fila do catálogo e deitariam fora os tipos de evento que não conhecem.
- **Limite:** consistência eventual, como no resto do lado *query*. Um exemplar perdido conta como empréstimo mas não entra na duração média, porque nunca foi devolvido.

## 3. Políticas de empréstimo

`/api/admin/lending-policies` mantém o contrato do P1 (`GET`, `POST`, `PUT`, `DELETE`, para `ADMIN` e `LIBRARIAN`). No P1 as alterações ficavam na memória do processo; com várias réplicas, cada uma aplicaria regras diferentes.

- **Estado na BD** (`lending_policy_settings`), lido em cada empréstimo e renovação: uma alteração vale em todas as réplicas a partir do pedido seguinte e sobrevive a um reinício. Custa uma leitura por operação de escrita.
- **Ordem:** primeiro a política dinâmica aplicável de maior prioridade; se não houver, as regras de seleção da [especificação](../../../../../Projeto_1/docs/ARQSOFT/ARQSOFT%202026-2027%20Lending%20Policies%20Specification%20v1.0.pdf) entre STANDARD e ADAPTIVE.
- **Valores inválidos:** `400`. Se a configuração de arranque ficar mais restrita do que uma alteração guardada, a alteração é ignorada com um erro no log e vale a configurada.

| Diferença em relação ao P1 | Porquê |
|---|---|
| `DELETE` de STANDARD ou ADAPTIVE repõe os valores de *setup* (`409` se não tiverem sido alterados) | Sem isto não havia forma de voltar atrás depois de um `PUT` |
| `POST` com o nome STANDARD ou ADAPTIVE dá `409` | São as políticas da especificação; alteram-se com `PUT` |
| Uma multa negativa dá `400` | O P1 ignorava-a em silêncio |
| `LONG_TERM`, `SHORT_TERM` e `PREMIUM` não são classes | No P1 nunca eram aplicadas a um empréstimo. Criam-se como políticas dinâmicas |

## 4. Verificação

Ensaio de 29/12/2026 no ambiente local, com os serviços reais atrás do *gateway*:

- Os empréstimos anteriores à migração apareceram nas estatísticas através do histórico.
- Uma política alterada numa réplica do `lms-lendings` foi aplicada pela outra no pedido seguinte; uma política dinâmica criada na segunda foi aplicada pela primeira.
- Uma devolução mudou as estatísticas; as sugestões seguiram os interesses do leitor; os *roles* responderam `403` como no P1.
- Com o MongoDB recriado vazio, o modelo de leitura voltou sozinho (livros, empréstimos e leitores), sem mensagens nas DLQ.

Os *stacks* Swarm já têm as rotas novas, mas ainda não foram executados com elas.
