# Latência por Operação — `hold_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 5.40 | 3.05 | 4.50 | 7.29 | 9.34 | 21.96 | 116.82 |
| `POST /api/books/search` | `op_search_books_ms` | 6.04 | 3.06 | 5.21 | 7.65 | 9.32 | 24.63 | 99.79 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 5.48 | 3.49 | 4.66 | 6.67 | 8.98 | 24.44 | 81.82 |
| `POST /api/public/login` | `op_login_ms` | 84.77 | 68.02 | 76.94 | 98.23 | 121.94 | 209.39 | 473.70 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 15.01 | 8.69 | 12.58 | 19.85 | 25.71 | 56.73 | 180.26 |
