#!/usr/bin/env bash
# Ambiente base local do P2: Postgres + RabbitMQ, lms-books (2 instâncias), lms-authnusers e lms-readers.
#   ./infra/dev-up.sh         sobe tudo (compila os serviços e constrói as imagens)
#   ./infra/dev-up.sh down    pára e remove os contentores (os volumes ficam)
# Requer Docker e JDK 21 (JAVA_HOME).
set -euo pipefail

INFRA="$(cd "$(dirname "$0")" && pwd)"
SERVICES="$INFRA/../services"
BASE=(-p lms-base -f "$INFRA/lms-books/docker-compose-rabbitmq+postgres.yml")
BOOKS=(-p lms-books -f "$INFRA/lms-books/docker-compose.yml")
USERS=(-p lms-users -f "$INFRA/lms-authnusers/docker-compose.yml")
READERS=(-p lms-readers -f "$INFRA/lms-readers/docker-compose.yml")

if [[ "${1:-up}" == "down" ]]; then
  docker compose "${READERS[@]}" down
  docker compose "${USERS[@]}" down
  docker compose "${BOOKS[@]}" down
  docker compose "${BASE[@]}" down
  exit 0
fi

docker compose "${BASE[@]}" up -d --wait
# Volumes criados antes de um serviço novo não têm a BD dele: o script é idempotente e cria só as que faltam.
docker exec -i postgres_in_lms_network psql -q -U postgres < "$INFRA/postgres-init/01-create-databases.sql"

for s in lms-books lms-authnusers lms-readers; do
  (cd "$SERVICES/$s" && ./mvnw -B -q package -DskipTests)
done

docker compose "${BOOKS[@]}" up -d --build
docker compose "${USERS[@]}" up -d --build
docker compose "${READERS[@]}" up -d --build

docker ps --filter network=lms_network --format 'table {{.Names}}\t{{.Image}}\t{{.Status}}\t{{.Ports}}'
