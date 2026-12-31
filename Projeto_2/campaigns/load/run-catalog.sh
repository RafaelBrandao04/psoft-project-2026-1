#!/usr/bin/env bash
# C-CATALOG (protocolo, secção 4.4 — ISSUE-25 / #54): pesquisa com milhares de livros, no MongoDB e no PostgreSQL do
# lms-books. Corre no fim da campanha de carga, porque enche o catálogo do Staging: depois, recriar o ambiente
# (environment.sh destroy staging && environment.sh up staging) para voltar aos 10 livros de referência.
#
#   LMS_USERNAME=... LMS_PASSWORD=... run-catalog.sh [--books 5000] [--repetitions 3] [--skip-seed]
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")" && pwd)"
COMMON_DIR="$SCRIPT_DIR/../common"
STACK=lms-staging
BASE_URL="http://localhost:8300"
BOOKS=5000
REPETITIONS=3
SKIP_SEED=false
CLIENT_IMAGE=lms-catalog-client:local

while [[ $# -gt 0 ]]; do
  case "$1" in
    --books) BOOKS="$2"; shift 2 ;;
    --repetitions) REPETITIONS="$2"; shift 2 ;;
    --skip-seed) SKIP_SEED=true; shift ;;
    -h|--help) sed -n '2,6p' "$0" | sed 's/^# \{0,1\}//'; exit 0 ;;
    *) echo "Opção desconhecida: $1" >&2; exit 2 ;;
  esac
done

PYTHON_CMD=()
for candidate in python3 python "py -3"; do
  read -r -a cmd <<< "$candidate"
  if "${cmd[@]}" -c 'import sys; raise SystemExit(sys.version_info < (3, 8))' >/dev/null 2>&1; then PYTHON_CMD=("${cmd[@]}"); break; fi
done
[[ ${#PYTHON_CMD[@]} -gt 0 ]] || { echo "Erro: Python 3.8+ não encontrado." >&2; exit 1; }
export PYTHONIOENCODING=utf-8

# Git Bash: sem isto, /run/secrets/... passava a caminho do Windows
docker() { MSYS_NO_PATHCONV=1 command docker "$@"; }
host_path() { if command -v cygpath >/dev/null 2>&1; then cygpath -m "$1"; else echo "$1"; fi; }
container_of() { docker ps -q --filter "label=com.docker.swarm.service.name=${STACK}_$1" --filter health=healthy | head -1; }

query="$(container_of books-query)"; postgres="$(container_of postgres-books)"; mongo="$(container_of mongo-books)"
[[ -n "$query" && -n "$postgres" && -n "$mongo" ]] || { echo "Erro: o Staging não está a correr." >&2; exit 1; }

echo ">>> [1/4] Imagem do cliente"
docker build -q -t "$CLIENT_IMAGE" - >/dev/null <<'DOCKERFILE'
FROM python:3.12.8-slim
RUN pip install --no-cache-dir --disable-pip-version-check "psycopg[binary]==3.2.3" "pymongo==4.10.1"
DOCKERFILE

if [[ "$SKIP_SEED" == false ]]; then
  : "${LMS_USERNAME:?defina LMS_USERNAME}" "${LMS_PASSWORD:?defina LMS_PASSWORD}"
  echo ">>> [2/4] A criar $BOOKS livros pela API"
  "${PYTHON_CMD[@]}" "$SCRIPT_DIR/catalog_search.py" seed --base-url "$BASE_URL" --books "$BOOKS"
fi

echo ">>> [3/4] A esperar que a projeção chegue ao MongoDB"
wanted="$(docker exec "$postgres" psql -U lms -d books_1 -Atc 'SELECT count(*) FROM book' | tr -d '\r')"
for (( i = 0; ; i++ )); do
  # shellcheck disable=SC2016
  projected="$(docker exec "$mongo" sh -c 'mongosh --quiet -u lms -p "$(cat /run/secrets/mongo_password)" \
    --authenticationDatabase admin books_query --eval "db.book_views.countDocuments({})"' | tr -d '\r')"
  [[ "$projected" != "$wanted" ]] || break
  (( i < 60 )) || { echo "Erro: MongoDB com $projected livros e PostgreSQL com $wanted." >&2; exit 1; }
  sleep 5
done
echo "    $projected livros nas duas bases"
sleep 30                                                   # sem outra carga: acabam as escritas pendentes

OUTPUT_DIR="$SCRIPT_DIR/results/$(date -u +%Y%m%d-%H%M%S)_c-catalog"
mkdir -p "$OUTPUT_DIR"
"$COMMON_DIR/collect-meta.sh" --campaign load --scenario c-catalog --env staging --repetition 1 --orchestrator swarm \
  --filter "^${STACK}_" --author "Daniel Silva" --notes "C-CATALOG: $wanted livros, $REPETITIONS repetições" \
  --output "$OUTPUT_DIR/run-meta.json"

echo ">>> [4/4] Medição"
# O contentor usa a rede de uma réplica query: chega às bases de dados pelo mesmo caminho que o serviço
PG_PASSWORD="$(docker exec "$postgres" cat /run/secrets/postgres_books_password | tr -d '\r\n')" \
MONGO_PASSWORD="$(docker exec "$mongo" cat /run/secrets/mongo_password | tr -d '\r\n')" \
  docker run --rm --network "container:$query" -e PG_PASSWORD -e MONGO_PASSWORD \
  -v "$(host_path "$SCRIPT_DIR"):/load:ro" -v "$(host_path "$OUTPUT_DIR"):/results" \
  "$CLIENT_IMAGE" python -B /load/catalog_search.py measure --books "$BOOKS" --repetitions "$REPETITIONS" --output-dir /results
cat "$OUTPUT_DIR/summary.md"
echo "Resultados: $OUTPUT_DIR"
echo "O catálogo do Staging ficou com $wanted livros: recriar o ambiente antes de outra campanha."
