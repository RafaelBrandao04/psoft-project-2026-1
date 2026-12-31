# Latência por Operação — `20261230-234758_staging-peak_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 9.32 | 2.96 | 6.89 | 14.76 | 19.86 | 45.84 | 300.78 |
| `POST /api/books/search` | `op_search_books_ms` | 10.87 | 4.49 | 8.24 | 17.56 | 22.92 | 46.07 | 168.83 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 10.68 | 4.03 | 7.40 | 15.62 | 21.77 | 49.91 | 363.13 |
| `POST /api/public/login` | `op_login_ms` | 143.46 | 84.37 | 134.24 | 200.09 | 240.05 | 297.71 | 519.06 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 30.75 | 12.83 | 22.73 | 59.01 | 76.46 | 121.89 | 227.91 |
