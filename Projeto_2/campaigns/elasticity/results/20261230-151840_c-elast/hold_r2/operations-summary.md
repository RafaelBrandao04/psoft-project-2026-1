# Latência por Operação — `hold_r2`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 9.59 | 3.06 | 5.89 | 9.94 | 13.75 | 89.04 | 975.39 |
| `POST /api/books/search` | `op_search_books_ms` | 10.23 | 3.73 | 6.64 | 10.84 | 15.06 | 86.82 | 869.20 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 10.08 | 3.38 | 5.86 | 9.79 | 14.33 | 88.59 | 727.08 |
| `POST /api/public/login` | `op_login_ms` | 118.94 | 68.38 | 103.42 | 145.54 | 182.46 | 633.00 | 1772.29 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 21.01 | 8.07 | 15.60 | 25.09 | 34.41 | 128.94 | 682.75 |
