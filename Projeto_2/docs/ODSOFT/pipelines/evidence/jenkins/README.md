# *Builds* do Jenkins do grupo

Cópia dos *builds* citados na [tabela de evidências](../../../evidence-and-interpretation.md#1-tabela-de-evidências), porque o Jenkins corre no portátil do Rafael e pode não estar disponível na avaliação.

- **`console.txt`** é o registo do *build* sem a saída da aplicação testada (registos do Spring, *stack traces*). Cada corte diz quantas linhas tirou.
- **Os outros ficheiros** são os que o *build* arquivou, escolhidos pelo que provam. Ao `k6-summary.json` foram retirados os *tokens* dos utilizadores de teste.
- **Sem segredos:** o Jenkins mascara as credenciais (`****`), e o [`export.py`](export.py) não escreve nada se encontrar um *token*, um JWT ou uma chave privada.
- **Email:** [`approval-email.txt`](approval-email.txt) é o pedido de aprovação do `lms-authnusers-cd` #1, sem os endereços.
- ***Commit*** é o do código que o Jenkins leu. Nos `-cd`, a versão promovida está no `promotion.md`.

**No Jenkins do Daniel** (numeração própria), com as mesmas regras de limpeza, mas copiados à parte, porque o `export.py` só lê o Jenkins do grupo:

| *Build* | Critérios | Resultado | Início (UTC) | Duração | *Commit* | O que mostra |
|---|---|---|---|---:|---|---|
| [`lms-authnusers-blue-green` #1](lms-authnusers-blue-green-1/) | 3.8 | `SUCCESS` | 2027-01-01 20:29 | 5 min | `61286c7` | Versão nova promovida, com 0 erros |
| [`lms-authnusers-blue-green` #2](lms-authnusers-blue-green-2/) | 3.8 | `UNSTABLE` | 2027-01-01 20:34 | 5 min | `61286c7` | Falha depois da troca: versão anterior reposta, com 0 erros |
| [`lms-authnusers-blue-green` #3](lms-authnusers-blue-green-3/) | 3.8 | `SUCCESS` | 2027-01-02 15:05 | 5 min | `11fbb34` | Código atual (`9a8b65c`) promovido, com 0 erros |
| [`lms-authnusers-blue-green` #4](lms-authnusers-blue-green-4/) | 3.8 | `UNSTABLE` | 2027-01-02 15:14 | 5 min | `11fbb34` | Falha depois da troca com o código atual: versão anterior reposta, com 0 erros |
| [`lms-authnusers-ci` #5](lms-authnusers-ci-5/) | 4.1, 4.4 | `SUCCESS` | 2027-01-01 23:46 | 5 min | `9a8b65c` | Testes do serviço com o código atual, incluindo os da *flag*; citado na [*release* gradual](../../../rollout-release/gradual-release.md#5-validação-automática-e-reproduzível) |

**No Jenkins do grupo:**

<!-- builds -->
| *Build* | Critérios | Resultado | Início (UTC) | Duração | *Commit* | O que mostra |
|---|---|---|---|---:|---|---|
| [`lms-books-ci` #12](lms-books-ci-12/) | 1.1, 1.2, 1.3, 1.5, 2.2 | `SUCCESS` | 2026-12-28 21:29 | 4 min | `fac533a` | Todas as etapas passam e a imagem é publicada |
| [`lms-books-ci` #13](lms-books-ci-13/) | 1.2 | `FAILURE` | 2026-12-28 22:23 | 1 min | `2c7e720` | Teste unitário a falhar: 1 em 198 |
| [`lms-books-ci` #14](lms-books-ci-14/) | 1.3 | `FAILURE` | 2026-12-28 22:25 | 1 min | `2c7e720` | Mutação abaixo do limiar: 76 % para 90 % |
| [`lms-books-ci` #15](lms-books-ci-15/) | 1.1 | `FAILURE` | 2026-12-28 22:28 | 2 min | `2c7e720` | Análise estática com 10 ocorrências |
| [`lms-books-ci` #18](lms-books-ci-18/) | 1.5, 2.2 | `SUCCESS` | 2026-12-30 14:19 | 12 min | `37c7cdf` | Imagem promovida pelo `lms-books-cd` #1 |
| [`lms-authnusers-ci` #12](lms-authnusers-ci-12/) | 1.5, 2.2 | `SUCCESS` | 2026-12-30 14:32 | 2 min | `a5cb82f` | Imagem promovida pelo `lms-authnusers-cd` #1 |
| [`lms-environments` #2](lms-environments-2/) | 2.1 | `SUCCESS` | 2026-12-30 14:32 | 8 min | `a5cb82f` | Produção criada a partir do código e verificada |
| [`lms-environments` #3](lms-environments-3/) | 2.1, 3.1 | `SUCCESS` | 2026-12-30 20:09 | 1 min | `2976eaf` | `lms-lendings` atualizado em produção antes do consumidor |
| [`lms-books-cd` #1](lms-books-cd-1/) | 3.1, 3.6 | `SUCCESS` | 2026-12-30 14:41 | 41 min | `a5cb82f` | Serviço A em produção sem intervenção |
| [`lms-books-cd` #2](lms-books-cd-2/) | 3.1, 3.6 | `FAILURE` | 2026-12-30 15:56 | 20 min | `f2bbe1e` | Falha induzida em *Staging*; a reposição também falhou (defeito corrigido) |
| [`lms-books-cd` #3](lms-books-cd-3/) | 3.1, 3.6 | `SUCCESS` | 2026-12-30 16:59 | 41 min | `fe3eee9` | Do push à produção sem intervenção |
| [`lms-books-cd` #5](lms-books-cd-5/) | 3.1, 3.6 | `FAILURE` | 2026-12-30 18:14 | 21 min | `3b8ef42` | *Smoke test* a falhar em *Staging*: versão anterior reposta, produção saltada |
| [`lms-books-cd` #6](lms-books-cd-6/) | 1.4, 3.1 | `FAILURE` | 2026-12-30 19:47 | 3 min | `2976eaf` | Versão recusada pelos contratos |
| [`lms-books-cd` #8](lms-books-cd-8/) | 1.4, 3.1, 3.6 | `SUCCESS` | 2026-12-30 20:10 | 33 min | `2976eaf` | A mesma versão aceite depois de atualizar o fornecedor |
| [`lms-authnusers-cd` #1](lms-authnusers-cd-1/) | 3.2, 3.6 | `SUCCESS` | 2026-12-30 15:22 | 20 min | `11f92d1` | Serviço B em produção depois da aprovação |
| [`lms-authnusers-cd` #2](lms-authnusers-cd-2/) | 3.2 | `ABORTED` | 2026-12-30 15:46 | 4 min | `f2bbe1e` | Rejeitado |
| [`lms-authnusers-cd` #3](lms-authnusers-cd-3/) | 3.2 | `ABORTED` | 2026-12-30 15:50 | 6 min | `f2bbe1e` | Prazo expirado |
| [`lms-authnusers-cd` #4](lms-authnusers-cd-4/) | 3.2, 3.6 | `SUCCESS` | 2026-12-30 16:57 | 76 min | `fe3eee9` | Aprovado, a partir de um push |
| [`lms-authnusers-cd` #5](lms-authnusers-cd-5/) | 3.2, 3.6 | `SUCCESS` | 2026-12-31 23:57 | 65 min | `651c6b2` | Aprovado, versão atual em produção |
| [`lms-books-canary` #1](lms-books-canary-1/) | 3.8 | `SUCCESS` | 2026-12-28 00:59 | 7 min | `578dfb8` | Promovida |
| [`lms-books-canary` #2](lms-books-canary-2/) | 3.8, 4.2 | `SUCCESS` | 2026-12-28 01:08 | 5 min | `578dfb8` | Revogada a 10 % |
| [`lms-books-canary` #3](lms-books-canary-3/) | 3.8, 4.2 | `UNSTABLE` | 2026-12-28 01:23 | 2 min | `37f39c6` | Revogada a 10 %, *build* `UNSTABLE` |
| [`lms-books-canary` #4](lms-books-canary-4/) | 3.8 | `SUCCESS` | 2026-12-28 21:45 | 6 min | `fac533a` | Promovida |
| [`lms-books-beta` #4](lms-books-beta-4/) | 4.4 | `SUCCESS` | 2026-12-28 16:06 | 7 min | `c0c29b8` | Chega a todos |
| [`lms-books-beta` #5](lms-books-beta-5/) | 4.4 | `UNSTABLE` | 2026-12-28 16:13 | 4 min | `c0c29b8` | Retida em `BETA` por falta de uso |
