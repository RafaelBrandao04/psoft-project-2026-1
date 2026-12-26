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
| [`infra/`](infra/) | `docker compose` por serviço, Traefik, Pact Broker, scripts de rollout (blue/green, canary) |
| [`ci/`](ci/) | Código Groovy partilhado pelos Jenkinsfiles dos serviços |
| [`campaigns/`](campaigns/) | Testes de carga, falha, update/rollback e elasticidade + resultados brutos |

Novos microserviços (ex.: lendings) devem ser criados em `services/<nome>/`, cada um com o seu `pom.xml`, `Dockerfile` e `Jenkinsfile`.

## Ambiente local

Requer Docker e JDK 21 (`JAVA_HOME`). A partir de `Projeto_2/`:

```bash
./infra/dev-up.sh        # Postgres + RabbitMQ, lms-books (8087, 8088), lms-authnusers (8084) e lms-readers (8085)
./infra/dev-up.sh down   # pára e remove os contentores (os volumes ficam)
```

As BDs `books_1`, `books_2`, `users_1` e `readers_1` são criadas por [`infra/postgres-init/`](infra/postgres-init/) na primeira vez que o volume do Postgres é inicializado (quem já inicializou o volume antes da adição de `readers_1` deve recriar o volume `lms-base_postgres_volume` ou criar a BD manualmente). RabbitMQ: <http://localhost:15672> (guest/guest).

Para as notificações do `lms-readers` saírem de facto (email, SMS, webhook), copiar [`infra/lms-readers/.env.example`](infra/lms-readers/.env.example) para `infra/lms-readers/.env` e preencher. Sem isso, cada canal só escreve no log.

O registo de leitores (`POST /api/readers`) cria a conta de acesso no `lms-authnusers`, por isso precisa dos dois serviços a correr.

## Notas

- `infra/traefik.yml` monta `./rollout/dynamic`: correr o `docker compose`/`docker stack` a partir de `infra/`.
- As imagens têm versões fixas (nada de `:latest`); as dos serviços seguem a versão do `pom.xml` e podem ser trocadas com `LMSBOOKS_TAG` / `LMSUSERS_TAG` / `LMSREADERS_TAG`.
