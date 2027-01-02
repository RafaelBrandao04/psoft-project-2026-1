# Ambientes como código: desenvolvimento, *staging* e produção

**Autor:** Gonçalo Neto · **Issue:** [`#43`](https://github.com/RafaelBrandao04/psoft-project-2026-1/issues/43) (`ISSUE-14`) · **Critério:** ODSOFT `2.1` · **Requisitos:** NFR5 e ≥2 instâncias em *staging* e em produção

Cada ambiente é um *stack* Docker Swarm criado do zero com um comando, a partir do código versionado. Os três usam a mesma definição; só mudam os parâmetros.

| Artefacto | Função |
|---|---|
| [`stack.yml`](../../../infra/environments/stack.yml) | Os quatro microserviços, bases de dados, *broker*, *gateway*, redes, volumes e segredos |
| [`development.env`](../../../infra/environments/development.env), [`staging.env`](../../../infra/environments/staging.env), [`production.env`](../../../infra/environments/production.env) | Parâmetros de cada ambiente: réplicas, portas e limites. Sem segredos |
| [`stack.development.yml`](../../../infra/environments/stack.development.yml) | Só em desenvolvimento: consola do Traefik |
| [`environment.sh`](../../../infra/environments/environment.sh) | Cria, atualiza e remove ambientes; atualiza um serviço |
| [`verify.sh`](../../../infra/environments/verify.sh) | Compara um ambiente em execução com o que o código declara |
| [`secrets-check.sh`](../../../infra/environments/secrets-check.sh) | Procura segredos no repositório, nas definições dos contentores e nos logs |
| [`messaging-check.sh`](../../../infra/environments/messaging-check.sh) | Avisa quando há eventos presos nas filas ou na Outbox ([secção 4.1](#41-alertas-de-eventos-presos)) |
| [`saga-demo.py`](../../../infra/environments/saga-demo.py) | Mostra uma Saga (RF1, RF2 ou RF3) ao vivo, com o estado em cada serviço. Cria dados, por isso recusa a produção |
| [`replica-probe.sh`](../../../infra/environments/replica-probe.sh) | Dá a cada réplica uma porta em `127.0.0.1`, para as suites de validação (`#46`) e a telemetria das campanhas (`#47`, `#52`) |
| [`gateway-fallback.yml`](../../../infra/environments/gateway-fallback.yml) | Um serviço sem nenhuma réplica responde `503`, e não `404` |
| [`stack.staging.yml`](../../../infra/environments/stack.staging.yml) | Só em *staging*: rota do Swagger do `lms-authnusers`, que o aprovador abre na [promoção](../pipelines/promotion.md) |
| [`Jenkinsfile`](../../../infra/environments/Jenkinsfile) | As mesmas operações num *job* do Jenkins. `IMAGES_FROM_CI` usa as últimas imagens publicadas pelo CI |

## 1. Os três ambientes

| | Desenvolvimento | *Staging* | Produção |
|---|---|---|---|
| *Stack* | `lms-dev` | `lms-staging` | `lms-production` |
| Entrada (única porta publicada) | `http://localhost:8200` | `http://localhost:8300` | `http://localhost:8400` |
| Réplicas de cada serviço | 1 | 2 | 2 |
| Réplicas do *gateway* | 1 | 2 | 2 |
| Consola do Traefik | `:8290` | não | não |
| Limites por réplica | 1 CPU, 640 MB | iguais aos de produção | 1 CPU, 640 MB |

O `lms-books` conta como dois serviços, `books-command` e `books-query` (CQRS), cada um com as suas réplicas. *Staging* tem a mesma topologia e os mesmos limites que produção, para que o que lá se mede seja válido.

O `dev-up.sh` continua a ser o ambiente de trabalho em Docker Compose de cada programador, com o monólito. O *stack* de desenvolvimento é o primeiro destino dos pipelines.

## 2. Utilização

Requer Docker, OpenSSL e Bash (Git Bash no Windows); `images` precisa também do JDK 21. A partir de `Projeto_2/infra/environments/`:

```bash
./environment.sh images                 # imagens locais lms-<serviço>:local, sem registo
./environment.sh up staging             # cria ou atualiza; pode repetir-se
./verify.sh staging                     # termina com 0 só se tudo passar
./secrets-check.sh staging              # idem: nenhum segredo fora do sítio
./messaging-check.sh staging            # idem: nenhum evento preso
./environment.sh deploy staging lms-books ghcr.io/rafaelbrandao04/lms-books@sha256:...
./environment.sh rollback staging lms-books <imagem anterior>   # versão saudável que responde mal
./environment.sh status staging
./environment.sh down staging           # remove os contentores; dados e segredos ficam
./environment.sh destroy staging        # remove tudo; em produção exige CONFIRM=lms-production
```

- **Imagens:** `BOOKS_IMAGE`, `AUTHNUSERS_IMAGE`, `READERS_IMAGE` e `LENDINGS_IMAGE` escolhem as versões. Sem elas, `up` mantém as que estão a correr, para uma alteração de infraestrutura não mudar a versão de um serviço.
- **Parâmetros:** uma variável exportada sobrepõe-se ao ficheiro do ambiente, por exemplo `BOOKS_QUERY_REPLICAS=4 ./environment.sh up staging`.
- **Servidor remoto (`#45`):** `./remote.sh ./environment.sh up production` faz o mesmo no servidor, por SSH ([remote-and-rollback](remote-and-rollback.md)).

### Primeiro arranque

`up` num ambiente novo segue uma ordem:
1. bases de dados e *broker*;
2. uma réplica do `lms-lendings`, para as filas existirem antes de os outros publicarem os livros e leitores iniciais (senão esses eventos perdem-se);
3. uma réplica dos restantes, com o perfil `bootstrap`: cada esquema é criado por um só processo;
4. todas as réplicas, já sem `bootstrap`.

O perfil `bootstrap` de `lms-books` e `lms-authnusers` pede `ddl-auto=create`, que apaga as tabelas a cada arranque. O *stack* impõe `update`, e a carga inicial corre uma só vez por ambiente.

## 3. Segredos

| Regra | Como |
|---|---|
| Nada no repositório | Palavras-passe e par de chaves JWT gerados por ambiente, diretamente para *Docker secrets* |
| Nada no `docker inspect` | Os segredos são ficheiros em memória (`/run/lms`, `/run/keys`), que o Spring lê com `configtree`. As variáveis de ambiente só têm caminhos |
| Nada nos logs | Os valores passam por *stdin*, nunca por argumentos, e os scripts só escrevem quantos segredos criaram |
| Mínimo privilégio | Cada serviço recebe só os seus. A chave privada JWT só existe no `authnusers` |
| Separação | Um *token* de um ambiente é recusado nos outros |

As chaves dos serviços externos (Google Books, API Ninjas, email) são opcionais: vêm das credenciais do Jenkins, ou do ambiente da *shell*, no primeiro `up`. O Jenkins nunca vê as palavras-passe das bases de dados.

**Quem recebe o quê**

| Segredo | Origem | `books-command` | `books-query` | `authnusers` | `readers` | `lendings` |
|---|---|:-:|:-:|:-:|:-:|:-:|
| Palavra-passe da base de dados própria | Gerada | ✓ | ✓ (MongoDB) | ✓ | ✓ | ✓ |
| Palavra-passe do RabbitMQ | Gerada | ✓ | ✓ | ✓ | ✓ | ✓ |
| Chave privada JWT | Gerada | | | ✓ | | |
| Chave pública JWT | Gerada | ✓ | ✓ | ✓ | ✓ | ✓ |
| Chave do Google Books | Jenkins, opcional | ✓ | | | | |
| Chave da API Ninjas | Jenkins, opcional | ✓ | ✓ | ✓ | ✓ | |
| Palavra-passe do email | Jenkins, opcional | | | | ✓ | |

**Credenciais do Jenkins**, só com o identificador no código:

| Credencial | Usada por |
|---|---|
| `ghcr-credentials` | CI, ambientes e promoção |
| `pact-broker-credentials` | CI e promoção |
| `lms-remote-ssh-key`, `lms-remote-known-hosts` | Servidor remoto (`#45`) |
| `lms-google-books-api-key`, `lms-api-ninjas-key`, `lms-mail-password` | Ambientes, só com `USE_API_KEYS` |

**Verificação.** O `secrets-check.sh` procura no repositório chaves privadas, *tokens* conhecidos e chaves de API. Num ambiente em execução, lê também os valores verdadeiros nos contentores e procura-os no repositório, nas definições dos serviços e nos logs. Nunca os escreve. O *job* do Jenkins corre-o depois do `verify.sh`.

## 4. Redes, volumes e *routing*

- **Uma rede por base de dados**, interna: o `lms-readers`, por exemplo, nem consegue resolver o nome da base do `lms-books`. É a *Database-per-Service* imposta pela infraestrutura. O *broker* está noutra rede interna e só o *gateway* publica uma porta.
- **A rede `edge` aceita contentores de fora do *stack*** (`attachable`), nos três ambientes, para o `replica-probe.sh` chegar a cada réplica. As redes das bases de dados e do *broker* não aceitam. Um ambiente criado antes desta alteração precisa de `down` e `up`, que mantêm os dados.
- **Um volume por base de dados** (4 PostgreSQL e 1 MongoDB), mais o do RabbitMQ e os das fotografias.
- **Traefik dinâmico:** as rotas estão nas etiquetas de cada serviço, por isso uma réplica nova recebe tráfego sem mudar o *gateway*. Cada Traefik só vê o seu *stack*, o que permite vários ambientes no mesmo Swarm. A mesma restrição foi acrescentada ao *stack* do *canary*.
- **`/api/lendings` vai para o `lms-lendings`.** O monólito não faz parte destes ambientes: guarda os dados em memória, por isso duas réplicas dariam respostas diferentes. Já não faz falta: as estatísticas do P1 (por exemplo `/api/books/top5`) são do `lms-books` *query* e as políticas de empréstimo do `lms-lendings`. Com `SERVICES=supplied` o `lms-lendings` não tem réplicas, por isso as estatísticas ficam vazias e as políticas respondem `404`.

### 4.1 Alertas de eventos presos

Um evento que ninguém consegue tratar não dá erros a quem usa o sistema: os pedidos continuam a responder `200`, mas uma Saga pode ficar por compensar. O `messaging-check.sh` torna isso visível, sem alterar nada no ambiente.

| Alerta | Significa | O que fazer |
|---|---|---|
| Mensagens numa `.dlq` | O consumidor recusou o evento 5 vezes, ou o conteúdo é inválido | Ver a causa no log do consumidor e corrigi-la. O reenvio é manual |
| Mensagens numa fila sem consumidores | O serviço está em baixo ou deixou de consumir | Repor o serviço: as mensagens são tratadas sozinhas |
| Outbox `FAILED` | O *broker* recusou o evento 5 vezes | Corrigir a causa e voltar a pôr em `PENDING` ([Iteração 2](../../ARQSOFT/system-to-be/ADD/add-iteracao-2-avail-compat.md)) |
| Outbox `PENDING` há 60 s ou mais | O evento não está a sair do serviço | Ver o RabbitMQ e o log do serviço |
| `UNKNOWN` | Uma fila ou BD não respondeu | Não é um resultado limpo: repor e repetir |

```bash
./messaging-check.sh production                       # uma vez: 0 sem alertas, 1 com alertas, 2 não foi possível verificar
ALERT_WEBHOOK_URL=https://... ./messaging-check.sh production --watch 30   # contínuo: avisa quando algo muda
```

- **Para avisar alguém, tem de estar a correr** com `--watch` e um *webhook* (formato do Slack), ou num *job* periódico que falhe com o código de saída. Nenhum dos dois está instalado: fica para o servidor (`#45`).
- **Lê a tabela da Outbox, e não as métricas.** O `/actuator/prometheus` do `lms-books` exige um *token*, e a tabela continua acessível com o serviço em baixo.

## 5. Decisões

| Decisão | Alternativas | Porquê |
|---|---|---|
| Docker Swarm | Compose; Kubernetes | O Compose não faz atualização gradual, *rollback* nem segredos cifrados. O Kubernetes faz, mas consome mais do que a máquina do grupo permite e não traz nada que a grelha peça |
| Uma definição com parâmetros | Um ficheiro completo por ambiente | Ficheiros separados divergem, e *staging* deixaria de representar produção |
| Ambientes no mesmo Swarm, isolados por *stack* | Um Swarm ou servidor por ambiente | É o que o *hardware* permite. Redes, volumes, segredos e portas são distintos, mas partilham a máquina: uma falha dela afeta todos. Separar é mudar o `DOCKER_HOST` |
| Uma instância PostgreSQL por serviço | Uma instância com várias bases | Falhas, credenciais, atualizações e volumes independentes, por cerca de 50 MB cada |
| Volumes locais | NFS ou base de dados gerida | Simples e rápido num só nó. Custo: os serviços com dados ficam presos ao *manager*, e não há alta disponibilidade dos dados |
| Imagem em camadas, sem *root* | JAR único | As dependências ficam em cache e cada versão publica só as classes do serviço |

## 6. Resultados

Ensaios de 28/12/2026 em Docker Desktop (29.8.2, um nó, 8 CPUs, 7,6 GB), com imagens locais. Os tempos são anteriores à vigilância por réplica introduzida na `#45` (hoje 120 s), que torna o `up` de *staging* e produção mais lento ([medições](remote-and-rollback.md#4-resultados)).

| Ensaio | Resultado |
|---|---|
| Desenvolvimento criado do zero | Pronto em 176 s |
| Desenvolvimento: `down` e novo `up` | Pronto em 79 s. Um empréstimo fechado antes continuava lá, e um *token* emitido antes continuava válido |
| Perda de exemplar (RF3) pelo *gateway* de desenvolvimento | Saga `COMPLETED` em 1,1 s, através dos quatro serviços |
| *Staging* completo criado do zero | Pronto em 321 s, 2 réplicas de cada serviço, [todas as verificações passam](evidence/staging-complete.txt) |
| Produção completa recriada do zero, depois de `destroy` | Pronto em 334 s, 2 réplicas de cada serviço, [todas as verificações passam](evidence/production-complete.txt) |
| *Staging* e produção em simultâneo, com os dois serviços fornecidos | Todas as verificações passam em [*staging*](evidence/side-by-side-staging.txt) e em [produção](evidence/side-by-side-production.txt). Um *token* de *staging* dá `200` em *staging* e `401` em produção |
| Atualização do `lms-authnusers` com *logins* contínuos | 120 s, 262 pedidos, 0 erros |
| Versão do `lms-authnusers` que não arranca | Revertida pelo Swarm em 14 s. 34 pedidos, 0 erros |
| Versão do `lms-books` em que só o lado *query* não arranca | O lado *command*, já atualizado, também voltou à versão anterior |

O `verify.sh` confirma, entre outras coisas, que um *token* assinado com a chave do repositório é recusado. Para garantir que este teste não passa por outro motivo, trocou-se a chave de uma instância pela do repositório: o mesmo *token* foi aceite.

**Memória.** Cada réplica Java ocupa entre 300 e 550 MB; um ambiente completo ocupa cerca de 4,5 GB. *Staging* e produção completos ao mesmo tempo não cabem nesta máquina, por isso o ensaio simultâneo usou os dois serviços fornecidos (`READERS_REPLICAS=0 LENDINGS_REPLICAS=0`). Atualizar todos os serviços de uma vez precisa de mais 2 GB, porque as réplicas novas arrancam antes de as antigas saírem. O servidor remoto (`#45`) precisa de cerca de 8 GB para um ambiente e 12 GB para os dois.

**Camadas.** Entre duas versões do `lms-books` com as mesmas dependências, a camada que muda tem 1,6 MB. As dependências, 118 MB, são reutilizadas.

**Problemas encontrados nos ensaios e corrigidos**
- No Windows, o `openssl` termina as linhas com CRLF e a palavra-passe ficava com um carácter inválido.
- O Swarm mantém o estado do último *rollback*, o que fazia falhar a atualização seguinte de outro serviço.
- Depois de um `docker service update`, o `docker stack deploy` ignora em silêncio o pedido para voltar à imagem anterior. O `up` confirma agora que as imagens em execução são as pedidas.
- Uma *config* do Swarm não se pode alterar: o `up` da produção falhou no Jenkins (`lms-environments` #4) só porque o `gateway-fallback.yml` tinha lá fins de linha CRLF. O nome da *config* leva agora o *hash* do conteúdo, e um ficheiro diferente cria uma nova.

**Segredos (30/12/2026).** No *staging*, o `secrets-check.sh` procurou 7 valores em 878 827 linhas de log de 39 contentores e não encontrou [nenhum](evidence/secrets-staging.txt). Para provar que a verificação falha quando deve:

| Fuga introduzida de propósito | Resultado |
|---|---|
| Num repositório de ensaio: chave privada nova, *token* do GitHub e chave de API | As três detetadas |
| Num contentor de ensaio: palavra-passe do RabbitMQ numa variável e no log, e um *token* de acesso no log | As três detetadas |

**Alertas (30/12/2026).** Provocámos falhas no *staging* com o `messaging-check.sh` a correr de 2 em 2 s. Detetou todas, avisou um *webhook* local e indicou quando acabaram ([registo](evidence/messaging-alerts.txt)). Cada verificação demora cerca de 4 s.

| Falha provocada | Resultado |
|---|---|
| Um evento `FAILED` e um `PENDING` há 90 s na Outbox | Dois alertas, código 1 |
| Mensagem para o `lms-readers`, com ele parado | Fila sem consumidores, código 1 |
| A mesma mensagem, inválida, depois de o `lms-readers` voltar | Alerta na DLQ, código 1 |
| RabbitMQ parado | `UNKNOWN`, código 2 |

**No Jenkins do grupo:** o `lms-environments` #2 criou produção com as imagens privadas do GHCR, com `SERVICES=supplied`, e passou todas as verificações do `verify.sh`. O #1 só deu a conhecer os parâmetros ao Jenkins e falhou, como previsto. O #5 (02/01/2027) mudou a versão do `lms-lendings` e do `lms-readers`, sem réplicas, com a produção ligada: o *gateway* foi substituído e respondeu a todos os 707 pedidos feitos durante a atualização. Dev e *Staging* foram criados pela [promoção](../pipelines/promotion.md#4-resultados).

## 7. Limites

- **Um só nó.** As duas réplicas protegem de falhas do processo e permitem atualizar sem parar, mas não protegem da falha da máquina.
- **Bases de dados e *broker* com uma instância.** São pontos únicos de falha, a considerar nas campanhas de disponibilidade (`#56`).
- **Contas iniciais.** Os três ambientes arrancam com os dados e as contas de demonstração, cujas palavras-passe estão no código. Num sistema real, a conta de bibliotecário de produção teria de ser criada de outra forma.
- **Chave de desenvolvimento no repositório.** O par RSA dos serviços fornecidos continua em `src/main/resources` e `src/test/resources`, para correr sem Docker. É público desde o P1, e o `verify.sh` confirma que nenhum ambiente o aceita.
- **Chave da API Ninjas exposta.** Já não está em nenhum ficheiro versionado do `Projeto_1` nem do `Projeto_2`, mas continua no histórico do Git. Só fica sem efeito quando for revogada na conta da API Ninjas.
- **Compose locais com `password`.** Só servem para desenvolvimento na máquina de cada um; os três ambientes não os usam.
- **`secrets-check.sh`:** só vê os logs dos contentores que ainda existem, e não percorre o histórico do Git. Ainda não correu no Jenkins.
- **`messaging-check.sh`:** um reinício do *broker* pode dar um alerta de alguns segundos, até os serviços voltarem a ligar-se. Não vê o conteúdo das mensagens, e não há ferramenta para reenviar as da DLQ.
- **Rotação de segredos** não está automatizada. Mudar uma palavra-passe exige alterá-la também na base de dados.
- **Sem TLS** no *gateway*. Fica para o servidor remoto (`#45`), que tem um nome público.
- **Dados sem cópia de segurança.** `destroy` apaga-os.
