# Latência por Operação — `staircase_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 8.27 | 3.17 | 5.35 | 14.28 | 21.65 | 52.40 | 164.02 |
| `POST /api/books/search` | `op_search_books_ms` | 9.62 | 3.91 | 6.47 | 16.76 | 23.97 | 53.73 | 141.36 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 8.46 | 3.49 | 5.73 | 13.79 | 19.78 | 52.77 | 163.82 |
| `POST /api/public/login` | `op_login_ms` | 608.28 | 72.27 | 137.30 | 2426.34 | 2904.34 | 3695.73 | 5137.54 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 25.89 | 9.84 | 19.88 | 38.60 | 52.46 | 106.25 | 497.81 |
