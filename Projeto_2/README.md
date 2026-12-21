# Projeto 2 — LMS em microserviços

Ponto de partida: os dois microserviços fornecidos pelos docentes (ver C1 em [`docs/enunciado/`](docs/enunciado/)).

## Estrutura

| Pasta | Conteúdo |
|---|---|
| [`docs/enunciado/`](docs/enunciado/) | Enunciados ARQSOFT/ODSOFT, C1, C2 e critérios de avaliação |
| [`docs/ARQSOFT/`](docs/ARQSOFT/) | ADD, ASR, cenários de qualidade com o PO, vistas, decisões e avaliação |
| [`docs/ODSOFT/`](docs/ODSOFT/) | Protocolo de medição, pipelines, campanhas e análise operacional |
| [`services/lms-authnusers/`](services/lms-authnusers/) | Microserviço de autenticação/utilizadores (`LMSUsers`) |
| [`services/lms-books/`](services/lms-books/) | Microserviço de livros (`LMSBooks`), inclui testes CDC (Pact) |
| [`infra/`](infra/) | `docker compose` por serviço, Traefik, Pact Broker, scripts de rollout (blue/green, canary) |
| [`ci/`](ci/) | Código Groovy partilhado pelos Jenkinsfiles dos serviços |
| [`campaigns/`](campaigns/) | Testes de carga, falha, update/rollback e elasticidade + resultados brutos |

Novos microserviços (ex.: readers, lendings) devem ser criados em `services/<nome>/`, cada um com o seu `pom.xml`, `Dockerfile` e `Jenkinsfile`.

## Ambiente local

Requer Docker e JDK 21 (`JAVA_HOME`). A partir de `Projeto_2/`:

```bash
./infra/dev-up.sh        # Postgres + RabbitMQ, lms-books (8087, 8088) e lms-authnusers (8084)
./infra/dev-up.sh down   # pára e remove os contentores (os volumes ficam)
```

As BDs `books_1`, `books_2` e `users_1` são criadas por [`infra/postgres-init/`](infra/postgres-init/) na primeira vez que o volume do Postgres é inicializado. RabbitMQ: <http://localhost:15672> (guest/guest).

## Notas

- `infra/traefik.yml` monta `./rollout/dynamic`: correr o `docker compose`/`docker stack` a partir de `infra/`.
- As imagens têm versões fixas (nada de `:latest`); as dos serviços seguem a versão do `pom.xml` e podem ser trocadas com `LMSBOOKS_TAG` / `LMSUSERS_TAG`.
