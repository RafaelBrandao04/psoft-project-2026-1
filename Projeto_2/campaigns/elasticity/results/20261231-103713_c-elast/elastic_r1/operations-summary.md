# Latência por Operação — `elastic_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 17.92 | 2.56 | 6.12 | 35.92 | 66.72 | 220.83 | 1052.25 |
| `POST /api/books/search` | `op_search_books_ms` | 19.22 | 3.44 | 6.98 | 38.74 | 67.59 | 229.11 | 682.13 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 17.34 | 3.20 | 6.07 | 35.20 | 63.99 | 204.92 | 605.94 |
| `POST /api/public/login` | `op_login_ms` | 911.81 | 67.77 | 142.29 | 3268.80 | 3885.43 | 5123.43 | 8526.87 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 30.22 | 9.33 | 17.22 | 61.71 | 90.51 | 195.88 | 401.91 |
