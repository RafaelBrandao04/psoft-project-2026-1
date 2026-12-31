# Latência por Operação — `20261231-003400_staging-staircase_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 663.41 | 3.25 | 22.65 | 312.88 | 588.57 | 33320.12 | 50280.59 |
| `POST /api/books/search` | `op_search_books_ms` | 629.22 | 3.91 | 24.77 | 334.85 | 599.63 | 30870.28 | 49898.85 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 717.34 | 3.51 | 21.62 | 304.30 | 568.69 | 33932.44 | 50337.13 |
| `POST /api/public/login` | `op_login_ms` | 15549.25 | 81.68 | 2264.75 | 59984.14 | 59984.95 | 59987.44 | 60007.96 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 200.34 | 10.40 | 55.34 | 198.23 | 307.15 | 977.22 | 40586.72 |
