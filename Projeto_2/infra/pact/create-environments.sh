#!/usr/bin/env bash
# Creates in the Pact Broker the environments the deployment pipelines record deployments in and
# can-i-deploy checks against (development, staging, production). Idempotent: existing ones are kept.
#
# Usage (from Projeto_2/):  ./infra/pact/create-environments.sh
# Broker and credentials come from PACT_BROKER_URL, PACT_BROKER_USERNAME and PACT_BROKER_PASSWORD;
# without them, the local broker of infra/PactDockerCompose.yml (http://localhost:9292, admin/admin).
set -euo pipefail

PACT_CLI_IMAGE="pactfoundation/pact-cli:1.5.0.5"
BROKER_URL="${PACT_BROKER_URL:-http://localhost:9292}"
export PACT_BROKER_USERNAME="${PACT_BROKER_USERNAME:-admin}"
export PACT_BROKER_PASSWORD="${PACT_BROKER_PASSWORD:-admin}"
# Inside the CLI container localhost is the container itself
CONTAINER_URL="$(echo "$BROKER_URL" | sed -E 's#://(localhost|127\.0\.0\.1)([:/]|$)#://host.docker.internal\2#')"

pact() {
  MSYS_NO_PATHCONV=1 docker run --rm --add-host=host.docker.internal:host-gateway \
    -e PACT_BROKER_BASE_URL="$CONTAINER_URL" -e PACT_BROKER_USERNAME -e PACT_BROKER_PASSWORD \
    "$PACT_CLI_IMAGE" pact-broker "$@"
}

existing="$(pact list-environments)"
for name in development staging production; do
  if grep -qE "\|\s*${name}\s*\|" <<<"$existing"; then
    echo "Environment ${name}: already exists"
    continue
  fi
  if [ "$name" = production ]; then
    pact create-environment --name "$name" --display-name "Production" --production
  else
    pact create-environment --name "$name" --display-name "${name^}" --no-production
  fi
done
pact list-environments
