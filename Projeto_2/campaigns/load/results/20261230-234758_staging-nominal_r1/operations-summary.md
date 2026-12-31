# Latência por Operação — `20261230-234758_staging-nominal_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 10.92 | 4.61 | 9.30 | 16.68 | 21.12 | 38.05 | 73.77 |
| `POST /api/books/search` | `op_search_books_ms` | 13.92 | 5.34 | 10.98 | 23.43 | 31.81 | 54.14 | 84.67 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 12.37 | 5.09 | 9.10 | 20.17 | 27.87 | 65.31 | 106.96 |
| `POST /api/public/login` | `op_login_ms` | 134.21 | 80.27 | 128.12 | 200.24 | 233.93 | 274.29 | 296.31 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 30.58 | 16.48 | 25.12 | 48.54 | 64.07 | 78.99 | 83.99 |
