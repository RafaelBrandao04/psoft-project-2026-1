# Latência por Operação — `fixed_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 7.81 | 2.28 | 5.23 | 13.11 | 19.75 | 47.43 | 158.28 |
| `POST /api/books/search` | `op_search_books_ms` | 8.86 | 2.80 | 6.14 | 14.35 | 21.17 | 52.20 | 194.87 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 7.77 | 3.22 | 5.47 | 12.54 | 17.86 | 45.77 | 128.94 |
| `POST /api/public/login` | `op_login_ms` | 212.40 | 67.89 | 125.79 | 478.20 | 727.48 | 1204.95 | 2113.35 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 21.14 | 8.74 | 16.81 | 34.91 | 43.43 | 68.51 | 459.88 |
