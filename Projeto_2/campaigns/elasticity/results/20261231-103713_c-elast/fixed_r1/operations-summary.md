# Latência por Operação — `fixed_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 6.97 | 1.43 | 4.76 | 10.57 | 16.85 | 48.27 | 175.55 |
| `POST /api/books/search` | `op_search_books_ms` | 8.03 | 3.57 | 5.69 | 12.03 | 18.20 | 49.76 | 197.70 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 7.02 | 3.31 | 5.07 | 10.50 | 15.28 | 41.52 | 139.13 |
| `POST /api/public/login` | `op_login_ms` | 151.41 | 69.35 | 101.26 | 309.12 | 419.11 | 830.22 | 1655.87 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 20.11 | 10.02 | 15.92 | 31.50 | 43.08 | 75.44 | 230.40 |
