# Latência por Operação — `elastic_r3`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 73.00 | 3.06 | 22.79 | 192.99 | 325.87 | 634.76 | 1625.54 |
| `POST /api/books/search` | `op_search_books_ms` | 78.28 | 3.81 | 24.39 | 204.83 | 331.49 | 718.58 | 1572.75 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 70.71 | 3.18 | 21.64 | 183.93 | 308.17 | 648.02 | 1618.59 |
| `POST /api/public/login` | `op_login_ms` | 19256.85 | 72.07 | 24839.31 | 32720.13 | 33648.21 | 35518.20 | 38716.26 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 58.25 | 7.99 | 34.10 | 130.46 | 182.47 | 348.20 | 680.42 |
