# Projeto 2 — LMS em microserviços

Ponto de partida: os dois microserviços fornecidos pelos docentes (ver C1 em [`docs/enunciado/`](docs/enunciado/)).

## Estrutura

| Pasta | Conteúdo |
|---|---|
| [`docs/enunciado/`](docs/enunciado/) | Enunciados ARQSOFT/ODSOFT, C1, C2 e critérios de avaliação |
| [`docs/ARQSOFT/`](docs/ARQSOFT/arqsoft-documentation.md) | Índice mestre de ARQSOFT: system-as-is, drivers, iterações ADD, padrões, RF, vistas e avaliação |
| [`docs/ODSOFT/`](docs/ODSOFT/odsoft-documentation.md) | Índice mestre de ODSOFT: critérios 1–4, pipelines, protocolo de medição, campanhas |
| [`docs/PSOFT/`](docs/PSOFT/) | Planeamento do grupo e resumos de trabalho por issue |
| [`services/lms-authnusers/`](services/lms-authnusers/) | Microserviço de autenticação/utilizadores (`LMSUsers`) |
| [`services/lms-books/`](services/lms-books/) | Microserviço de livros (`LMSBooks`), inclui testes CDC (Pact) |
| [`services/lms-readers/`](services/lms-readers/) | Microserviço de leitores (`LMSReaders`), Outbox e Notificações P1 |
| [`infra/`](infra/) | `docker compose` por serviço, Traefik, Pact Broker, scripts de rollout (blue/green, canary) e de *release* (beta) |
| [`infra/environments/`](infra/environments/) | Desenvolvimento, *staging* e produção em Docker Swarm, a partir de uma só definição ([documentação](docs/ODSOFT/provisioning/environments.md)) |
| [`infra/promotion/`](infra/promotion/) | Pipelines que levam as imagens do CI até produção: `lms-books` automático, `lms-authnusers` com aprovação ([documentação](docs/ODSOFT/pipelines/promotion.md)) |
| [`ci/`](ci/) | Código Groovy partilhado pelos Jenkinsfiles dos serviços |
| [`campaigns/`](campaigns/) | Testes de carga, falha, update/rollback e elasticidade + resultados brutos |

Novos microserviços (ex.: lendings) devem ser criados em `services/<nome>/`, cada um com o seu `pom.xml`, `Dockerfile` e `Jenkinsfile`.

## Ambiente local

Requer Docker e JDK 21 (`JAVA_HOME`). A partir de `Projeto_2/`:

```bash
./infra/dev-up.sh        # compila o monólito do P1 e sobe tudo atrás do gateway
./infra/dev-up.sh down   # pára e remove os contentores (os volumes ficam)
```

| O quê | Onde |
|---|---|
| **Gateway** (única entrada, rotas Strangler Fig/API-led) | <http://localhost:8000> |
| Dashboard do Traefik (rotas e estado de cada réplica) | <http://localhost:8090> |
| `lms-books` *command* (2 réplicas, PostgreSQL `books_1`) | 8087, 8088 |
| `lms-books` *query* (`LMSBOOKS_QUERY_REPLICAS`, 2 por omissão, MongoDB) | só pelo *gateway* |
| `lms-authnusers`, `lms-readers` | 8084, 8085 |
| Monólito do P1 (destino por omissão; nenhuma rota de negócio depende dele) | só pelo *gateway* |
| RabbitMQ | <http://localhost:15672> (guest/guest) |

As rotas estão nas etiquetas de [`infra/lms-books/docker-compose.yml`](infra/lms-books/docker-compose.yml) e em [`infra/gateway/dynamic/routes.yml`](infra/gateway/dynamic/routes.yml); a tabela com as prioridades está na [ADD Iteração 1](docs/ARQSOFT/system-to-be/ADD/add-iteracao-1-perf-apiled.md), secção 5.3. Em Windows o Traefik não deteta alterações ao `routes.yml` (montagem de ficheiros do Docker Desktop): depois de o editar, `docker restart gateway_in_lms_network`.

As BDs dos serviços são criadas por [`infra/postgres-init/`](infra/postgres-init/), que o `dev-up.sh` volta a aplicar em cada arranque (idempotente). O modelo de leitura do catálogo não tem volume: cada réplica *query* verifica-o de 10 em 10 s e pede um *snapshot* ao lado *command* quando está vazio ou depois de uma falha do MongoDB.

As fontes bibliográficas externas (Google Books, Open Library, CrossRef) precisam de saída HTTPS. Numa rede que interceta TLS falham com `PKIX path building failed` e o `GET /api/books/external/{isbn}` responde `404`; o resto do catálogo funciona. A chave do Google Books é opcional (`GOOGLE_BOOKS_API_KEY`).

Para as notificações do `lms-readers` saírem de facto (email, SMS, webhook), copiar [`infra/lms-readers/.env.example`](infra/lms-readers/.env.example) para `infra/lms-readers/.env` e preencher. Sem isso, cada canal só escreve no log. Para ver os emails sem os enviar para fora, usar o Mailpit: `docker compose -p mailpit -f infra/MailpitDockerCompose.yml up -d --wait` e abrir <http://localhost:8025>.

O registo de leitores (`POST /api/readers`) cria a conta de acesso no `lms-authnusers`, por isso precisa dos dois serviços a correr.

## Notas

- `infra/traefik.yml` (Swarm, scripts de rollout) monta `./rollout/dynamic`: correr o `docker stack` a partir de `infra/`. O *gateway* do ambiente local é o de `infra/gateway/`.
- As imagens têm versões fixas (nada de `:latest`); as dos serviços seguem a versão do `pom.xml` e podem ser trocadas com `LMSBOOKS_TAG` / `LMSUSERS_TAG` / `LMSREADERS_TAG`.
