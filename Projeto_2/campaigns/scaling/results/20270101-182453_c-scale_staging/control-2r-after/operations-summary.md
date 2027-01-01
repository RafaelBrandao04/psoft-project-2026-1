# Latência por Operação — `control-2r-after`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 40.56 | 3.68 | 25.93 | 82.76 | 118.36 | 256.37 | 641.21 |
| `POST /api/books/search` | `op_search_books_ms` | 41.84 | 4.66 | 26.91 | 86.22 | 121.99 | 262.25 | 634.14 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 39.31 | 3.79 | 23.20 | 79.16 | 117.56 | 297.68 | 578.57 |
| `POST /api/public/login` | `op_login_ms` | 20806.31 | 434.54 | 23835.40 | 31807.70 | 32296.80 | 33070.77 | 34397.70 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 62.29 | 12.50 | 49.15 | 110.73 | 137.14 | 230.13 | 342.02 |
