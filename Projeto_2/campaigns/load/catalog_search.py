#!/usr/bin/env python3
"""C-CATALOG (protocolo, secção 4.4 — ISSUE-25 / #54): a mesma pesquisa no MongoDB e no PostgreSQL do lms-books.

  seed      cria os livros pela API (só biblioteca padrão; corre no host)
  measure   mede as pesquisas nas duas bases de dados (pymongo e psycopg; corre num contentor, ver run-catalog.sh)

As credenciais vêm só do ambiente e nunca são escritas nos resultados.
"""
from __future__ import annotations

import argparse
import concurrent.futures
import json
import os
import random
import statistics
import sys
import time
import urllib.parse
from pathlib import Path

BOOTSTRAP_BOOKS = 10
SEED = 20261230
GENRES = ["Fantasia", "Informação", "Romance", "Infantil", "Thriller"]
# Os 6 filtros de SEARCH_FILTERS do load-mix.js (confirmado em test_load_scripts.py)
FILTERS = [
    ("genre", "Infantil"),
    ("genre", "Fantasia"),
    ("genre", "Thriller"),
    ("title", "O "),
    ("authorName", "Manuel"),
    ("authorName", "J R R"),
]
PAGE = 10
WARMUP = 50
MEASURED = 200


# ------------------------------------------------------------------------------------------- dataset
def isbn13(number: int) -> str:
    digits = f"979{number:09d}"
    total = sum(int(d) * (1 if i % 2 == 0 else 3) for i, d in enumerate(digits))
    return digits + str((10 - total % 10) % 10)


def generate_books(count: int, authors: list[int], seed: int = SEED) -> list[dict]:
    """Livros iguais em todas as execuções: títulos únicos, 1 ou 2 autores, os 5 géneros do bootstrap."""
    rng = random.Random(seed)
    articles = ["O ", "A ", "Os ", "As ", "Um ", "Uma ", ""]
    nouns = ["Jardim", "Segredo", "Viagem", "Casa", "Rio", "Noite", "Cidade", "Mapa", "Livro", "Vento", "Ilha", "Relógio"]
    adjectives = ["Perdido", "Antigo", "Breve", "Azul", "Distante", "Invisível", "Secreto", "Longo", "Claro", "Novo"]
    words = [w.lower() for w in nouns + adjectives]
    books = []
    for i in range(count):
        books.append({
            "isbn": isbn13(i + 1),
            "title": f"{rng.choice(articles)}{rng.choice(nouns)} {rng.choice(adjectives)} {i + 1:05d}",
            "genre": rng.choice(GENRES),
            "description": " ".join(rng.choice(words) for _ in range(60)),
            "authors": rng.sample(authors, rng.choice([1, 1, 2])),
        })
    return books


def seed(args: argparse.Namespace) -> int:
    from measure_propagation_lag import http_request, login_jwt

    base = args.base_url.rstrip("/")
    token = login_jwt(base, os.environ["LMS_USERNAME"], os.environ["LMS_PASSWORD"], 10)
    auth = {"Authorization": f"Bearer {token}"}
    names = ["Manuel", "Antoine", "Alexandre", "Filipe", "Ricardo", "Freida", "J R R", "Gardner", "Lisa"]
    authors = []
    for name in names:
        status, _, body = http_request("GET", f"{base}/api/authors?name={urllib.parse.quote(name)}", headers=auth)
        parsed = json.loads(body) if status == 200 else []
        items = parsed if isinstance(parsed, list) else parsed.get("items", [])
        if len(items) != 1:
            raise SystemExit(f"Autor de bootstrap '{name}': esperado 1, encontrados {len(items)} (HTTP {status})")
        authors.append(int(items[0]["authorNumber"]))

    def create(book: dict) -> int:
        form = urllib.parse.urlencode({k: book[k] for k in ("title", "genre", "description", "authors")}, doseq=True)
        for attempt in range(3):
            status, _, _ = http_request("PUT", f"{base}/api/books/{book['isbn']}", body=form.encode("utf-8"),
                                        headers={**auth, "Content-Type": "application/x-www-form-urlencoded"})
            # 409: já criado, por uma execução anterior ou por um pedido repetido
            if status in (200, 201, 409):
                return status
            time.sleep(1 + attempt)
        return status

    started = time.monotonic()
    with concurrent.futures.ThreadPoolExecutor(args.workers) as pool:
        statuses = list(pool.map(create, generate_books(args.books, authors)))
    failed = [s for s in statuses if s not in (200, 201, 409)]
    print(f"Livros: {len(statuses) - len(failed)}/{len(statuses)} em {time.monotonic() - started:.0f} s")
    return 1 if failed else 0


# ------------------------------------------------------------------------------------------- queries
# Uma só consulta, com os mesmos dados que o documento do MongoDB já traz (género e autores). A ordenação e os
# prefixos usam a collation "C" porque o MongoDB compara bytes: com a da base de dados, a primeira página era outra.
SQL = """SELECT b.isbn, b.title, b.description, b.version, g.genre,
       (SELECT json_agg(json_build_object('authorNumber', a.author_number, 'name', a.name))
          FROM book_authors ba JOIN author a ON a.author_number = ba.authors_author_number
         WHERE ba.book_pk = b.pk) AS authors
  FROM book b JOIN genre g ON g.pk = b.genre_pk
 WHERE {where}
 ORDER BY b.title COLLATE "C" LIMIT 10"""
WHERE = {
    "genre": 'g.genre COLLATE "C" LIKE %s',
    "title": 'b.title COLLATE "C" LIKE %s',
    "authorName": """EXISTS (SELECT 1 FROM book_authors x JOIN author y ON y.author_number = x.authors_author_number
             WHERE x.book_pk = b.pk AND y.name COLLATE "C" LIKE %s)""",
}
MONGO_FIELD = {"genre": "genre", "title": "title", "authorName": "authors.name"}
# Equivalentes aos de ReadModelIndexes (title, genre, authors.name) e às chaves das junções, que o documento dispensa
INDEXES = {
    "cat_book_title": 'book (title COLLATE "C")',
    "cat_genre_name": 'genre (genre COLLATE "C")',
    "cat_book_genre": "book (genre_pk)",
    "cat_author_name": 'author (name COLLATE "C")',
    "cat_ba_book": "book_authors (book_pk)",
    "cat_ba_author": "book_authors (authors_author_number)",
}


def percentile(values: list[float], pct: float) -> float:
    ordered = sorted(values)
    k = (len(ordered) - 1) * pct / 100
    low = int(k)
    high = min(low + 1, len(ordered) - 1)
    return ordered[low] + (ordered[high] - ordered[low]) * (k - low)


def decide(mongo_p95: list[float], postgres_p95: list[float]) -> str:
    """Regra do protocolo: ganha só com mediana menor e intervalos das repetições sem sobreposição."""
    if statistics.median(mongo_p95) < statistics.median(postgres_p95) and max(mongo_p95) < min(postgres_p95):
        return "mongodb"
    if statistics.median(postgres_p95) < statistics.median(mongo_p95) and max(postgres_p95) < min(mongo_p95):
        return "postgresql"
    return "empate"


def order_of(repetition: int) -> list[str]:
    pair = ["mongodb", "postgresql-indices"]
    return pair if repetition % 2 else pair[::-1]


def measure(args: argparse.Namespace) -> int:
    import psycopg
    import pymongo

    pg = psycopg.connect(host="postgres-books", dbname="books_1", user="lms",
                         password=os.environ["PG_PASSWORD"], autocommit=True)
    client = pymongo.MongoClient("mongo-books", 27017, username="lms", password=os.environ["MONGO_PASSWORD"],
                                 authSource="admin", maxPoolSize=1)
    views = client["books_query"]["book_views"]

    counts = {"postgresql": pg.execute("SELECT count(*) FROM book").fetchone()[0], "mongodb": views.count_documents({})}
    print(f"Livros: {counts}")
    if counts["postgresql"] != counts["mongodb"] or counts["postgresql"] < args.books + BOOTSTRAP_BOOKS:
        raise SystemExit("As duas bases não têm os mesmos livros, ou faltam livros: esperar pela projeção e repetir")

    def in_postgres(field: str, prefix: str) -> list[str]:
        return [r[0] for r in pg.execute(SQL.format(where=WHERE[field]), (prefix + "%",)).fetchall()]

    def in_mongo(field: str, prefix: str) -> list[str]:
        cursor = views.find({MONGO_FIELD[field]: {"$regex": "^" + prefix}}).sort("title", 1).limit(PAGE)
        return [d["_id"] for d in cursor]

    def drop_indexes() -> None:
        for name in INDEXES:
            pg.execute(f"DROP INDEX IF EXISTS {name}")
        pg.execute("VACUUM ANALYZE")

    def create_indexes() -> None:
        for name, target in INDEXES.items():
            pg.execute(f"CREATE INDEX IF NOT EXISTS {name} ON {target}")
        pg.execute("VACUUM ANALYZE")

    drop_indexes()
    for field, prefix in FILTERS:
        a, b = in_postgres(field, prefix), in_mongo(field, prefix)
        if a != b or len(a) != PAGE:
            raise SystemExit(f"Resultados diferentes em {field}='{prefix}':\n  PostgreSQL {a}\n  MongoDB    {b}")
    print("Os 6 filtros dão os mesmos livros, pela mesma ordem, nas duas bases")

    def run(search) -> dict:
        per_filter, everything = {}, []
        for field, prefix in FILTERS:
            for _ in range(WARMUP):
                search(field, prefix)
            times = []
            for _ in range(MEASURED):
                t0 = time.perf_counter()
                search(field, prefix)
                times.append((time.perf_counter() - t0) * 1000)
            everything += times
            per_filter[f"{field}={prefix}"] = {"p50": percentile(times, 50), "p95": percentile(times, 95)}
        return {"p50": percentile(everything, 50), "p95": percentile(everything, 95), "filters": per_filter}

    runs: dict[str, list[dict]] = {"postgresql-servico": [], "mongodb": [], "postgresql-indices": []}
    plans: dict[str, dict] = {"servico": {}, "indices": {}}
    for repetition in range(1, args.repetitions + 1):
        drop_indexes()
        runs["postgresql-servico"].append(run(in_postgres))
        if repetition == 1:
            plans["servico"] = explain(pg)
        create_indexes()
        if repetition == 1:
            plans["indices"] = explain(pg)
        for target in order_of(repetition):
            runs[target].append(run(in_mongo if target == "mongodb" else in_postgres))
        print(f"r{repetition}: " + ", ".join(f"{k} p95={v[-1]['p95']:.2f} ms" for k, v in runs.items()))

    version = {"postgresql": pg.execute("SHOW server_version").fetchone()[0],
               "mongodb": client.server_info()["version"]}
    drop_indexes()
    p95 = {k: [r["p95"] for r in v] for k, v in runs.items()}
    result = {"books": counts, "seed": SEED, "warmup": WARMUP, "measured_per_filter": MEASURED,
              "repetitions": args.repetitions, "versions": version, "runs": runs, "plans": plans,
              "decision": decide(p95["mongodb"], p95["postgresql-indices"]),
              "decision_without_indexes": decide(p95["mongodb"], p95["postgresql-servico"])}
    (args.output_dir / "catalog-search.json").write_text(
        json.dumps(result, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    (args.output_dir / "summary.md").write_text(to_markdown(result), encoding="utf-8")
    print(f"Decisão: {result['decision']}")
    return 0


def explain(pg) -> dict:
    out = {}
    for field, prefix in FILTERS:
        rows = pg.execute("EXPLAIN (ANALYZE, BUFFERS) " + SQL.format(where=WHERE[field]), (prefix + "%",)).fetchall()
        out[f"{field}={prefix}"] = [r[0] for r in rows]
    return out


def to_markdown(result: dict) -> str:
    names = {"mongodb": "MongoDB", "postgresql-indices": "PostgreSQL, índices equivalentes",
             "postgresql-servico": "PostgreSQL, índices do serviço"}
    lines = ["# C-CATALOG: pesquisa num catálogo grande", "",
             f"{result['books']['postgresql']} livros em cada base. {result['repetitions']} repetições de 6 filtros × "
             f"{result['measured_per_filter']} pedidos, depois de {result['warmup']} de aquecimento. Tempos em ms.", "",
             "| Base de dados | `p50` mediana | `p95` mediana (mín.–máx.) |", "|---|---:|---:|"]
    for key, name in names.items():
        runs = result["runs"][key]
        p95 = [r["p95"] for r in runs]
        lines.append(f"| {name} | {statistics.median(r['p50'] for r in runs):.2f} | "
                     f"{statistics.median(p95):.2f} ({min(p95):.2f}–{max(p95):.2f}) |")
    lines += ["", "| `p95` mediana por filtro | " + " | ".join(names.values()) + " |", "|---|---:|---:|---:|"]
    for f in result["runs"]["mongodb"][0]["filters"]:
        cells = [f"{statistics.median(r['filters'][f]['p95'] for r in result['runs'][k]):.2f}" for k in names]
        lines.append(f"| `{f}` | " + " | ".join(cells) + " |")
    label = {"mongodb": "o MongoDB ganha", "postgresql": "o PostgreSQL ganha", "empate": "empate"}
    lines += ["", f"**Regra do protocolo (índices equivalentes):** {label[result['decision']]}. "
              f"Com os índices que o serviço cria: {label[result['decision_without_indexes']]}.", ""]
    return "\n".join(lines)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = parser.add_subparsers(dest="command", required=True)
    s = sub.add_parser("seed")
    s.add_argument("--base-url", default="http://localhost:8300")
    s.add_argument("--books", type=int, default=5000)
    s.add_argument("--workers", type=int, default=4)
    m = sub.add_parser("measure")
    m.add_argument("--books", type=int, default=5000)
    m.add_argument("--repetitions", type=int, default=3)
    m.add_argument("--output-dir", type=Path, required=True)
    args = parser.parse_args()
    return seed(args) if args.command == "seed" else measure(args)


if __name__ == "__main__":
    sys.exit(main())
