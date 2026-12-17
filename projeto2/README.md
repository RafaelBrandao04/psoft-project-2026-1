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

## Notas

- `infra/traefik.yml` monta `./rollout/dynamic`: correr o `docker compose`/`docker stack` a partir de `infra/`.
- Os ficheiros em `infra/lms-*/` vieram dos serviços originais e ainda têm `build.context: ..`. Isso tem de ser corrigido para `../../services/<serviço>` (pendente, juntamente com as restantes correções aos microserviços fornecidos).
