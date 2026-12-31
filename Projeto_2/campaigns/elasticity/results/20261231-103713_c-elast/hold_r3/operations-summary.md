# Latência por Operação — `hold_r3`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 6.14 | 3.20 | 5.61 | 8.67 | 10.11 | 15.61 | 100.83 |
| `POST /api/books/search` | `op_search_books_ms` | 7.09 | 3.71 | 6.49 | 9.73 | 11.45 | 19.68 | 76.21 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 6.31 | 3.47 | 5.71 | 8.56 | 10.11 | 14.70 | 80.96 |
| `POST /api/public/login` | `op_login_ms` | 113.36 | 72.78 | 102.62 | 153.13 | 168.84 | 251.38 | 1071.81 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 20.54 | 8.18 | 13.22 | 20.48 | 23.06 | 40.63 | 1145.90 |
