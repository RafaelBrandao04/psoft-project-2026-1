#!/usr/bin/env bash
# Ambiente base local do P2, atrás do gateway (http://localhost:${GATEWAY_PORT:-8000}):
#   Postgres + RabbitMQ; lms-books (2 réplicas command, 2 query + MongoDB); lms-authnusers; lms-readers; lms-lendings (2 réplicas);
#   monólito do P1 (Strangler Fig) e gateway Traefik (dashboard em http://localhost:${GATEWAY_DASHBOARD_PORT:-8090}).
#   ./infra/dev-up.sh         sobe tudo (compila os serviços e o monólito e constrói as imagens)
#   ./infra/dev-up.sh down    pára e remove os contentores (os volumes ficam)
# Requer Docker e JDK 21 (JAVA_HOME).
set -euo pipefail

INFRA="$(cd "$(dirname "$0")" && pwd)"
SERVICES="$INFRA/../services"
MONOLITH="$INFRA/../../Projeto_1"
BASE=(-p lms-base -f "$INFRA/lms-books/docker-compose-rabbitmq+postgres.yml")
BOOKS=(-p lms-books -f "$INFRA/lms-books/docker-compose.yml")
USERS=(-p lms-users -f "$INFRA/lms-authnusers/docker-compose.yml")
READERS=(-p lms-readers -f "$INFRA/lms-readers/docker-compose.yml")
LENDINGS=(-p lms-lendings -f "$INFRA/lms-lendings/docker-compose.yml")
MONO=(-p lms-monolith -f "$INFRA/lms-monolith/docker-compose.yml")
GATEWAY=(-p lms-gateway -f "$INFRA/gateway/docker-compose.yml")

if [[ "${1:-up}" == "down" ]]; then
  docker compose "${GATEWAY[@]}" down
  docker compose "${MONO[@]}" down
  docker compose "${LENDINGS[@]}" down
  docker compose "${READERS[@]}" down
  docker compose "${USERS[@]}" down
  docker compose "${BOOKS[@]}" down
  docker compose "${BASE[@]}" down
  exit 0
fi

docker compose "${BASE[@]}" up -d --wait
# Volumes criados antes de um serviço novo não têm a BD dele: o script é idempotente e cria só as que faltam.
docker exec -i postgres_in_lms_network psql -q -U postgres < "$INFRA/postgres-init/01-create-databases.sql"

for s in lms-books lms-authnusers lms-readers lms-lendings; do
  (cd "$SERVICES/$s" && ./mvnw -B -q package -DskipTests)
done
(cd "$MONOLITH" && ./mvnw -B -q package -DskipTests -Dskip.unit.tests=true -Dskip.mutation.tests=true)

# O lms-lendings primeiro: os outros publicam os dados iniciais ao arrancar, e sem a fila dele esses eventos perdem-se
docker compose "${LENDINGS[@]}" up -d --build --wait
docker compose "${BOOKS[@]}" up -d --build --wait
docker compose "${USERS[@]}" up -d --build --wait
docker compose "${READERS[@]}" up -d --build --wait
docker compose "${MONO[@]}" up -d --build
docker compose "${GATEWAY[@]}" up -d --wait

docker ps --filter network=lms_network --format 'table {{.Names}}\t{{.Image}}\t{{.Status}}\t{{.Ports}}'
