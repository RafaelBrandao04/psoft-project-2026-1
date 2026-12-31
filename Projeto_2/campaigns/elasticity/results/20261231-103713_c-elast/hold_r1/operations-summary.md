# Latência por Operação — `hold_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 5.16 | 3.01 | 4.51 | 7.33 | 8.90 | 12.71 | 55.78 |
| `POST /api/books/search` | `op_search_books_ms` | 5.94 | 2.30 | 5.27 | 8.07 | 9.47 | 13.88 | 70.85 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 5.39 | 3.31 | 4.72 | 6.98 | 8.45 | 14.29 | 110.70 |
| `POST /api/public/login` | `op_login_ms` | 89.12 | 67.91 | 77.94 | 127.84 | 147.88 | 194.07 | 301.88 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 13.85 | 8.76 | 12.47 | 19.62 | 22.91 | 35.50 | 56.79 |
