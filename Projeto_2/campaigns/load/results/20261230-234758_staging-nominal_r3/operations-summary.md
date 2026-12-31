# Latência por Operação — `20261230-234758_staging-nominal_r3`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 9.44 | 4.06 | 7.79 | 13.53 | 18.71 | 36.39 | 125.74 |
| `POST /api/books/search` | `op_search_books_ms` | 10.55 | 5.04 | 8.62 | 16.47 | 21.93 | 40.78 | 68.27 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 10.20 | 4.57 | 7.78 | 16.64 | 22.04 | 42.22 | 104.27 |
| `POST /api/public/login` | `op_login_ms` | 131.55 | 77.50 | 120.22 | 186.89 | 219.45 | 263.15 | 352.21 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 28.99 | 14.38 | 26.48 | 42.02 | 50.88 | 71.11 | 83.04 |
