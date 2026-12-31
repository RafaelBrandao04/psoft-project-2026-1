# Latência por Operação — `hold_r2`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 4.75 | 1.96 | 4.30 | 6.37 | 7.66 | 10.13 | 55.56 |
| `POST /api/books/search` | `op_search_books_ms` | 5.35 | 3.65 | 5.01 | 6.79 | 7.74 | 10.69 | 49.87 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 4.73 | 3.37 | 4.49 | 5.72 | 6.33 | 9.44 | 22.09 |
| `POST /api/public/login` | `op_login_ms` | 78.06 | 67.51 | 75.31 | 85.42 | 92.89 | 118.38 | 246.95 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 12.32 | 8.10 | 11.52 | 15.15 | 17.96 | 24.26 | 39.71 |
