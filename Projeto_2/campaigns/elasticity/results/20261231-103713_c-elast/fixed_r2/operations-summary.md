# Latência por Operação — `fixed_r2`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 12.58 | 2.44 | 7.85 | 21.73 | 29.85 | 68.55 | 669.32 |
| `POST /api/books/search` | `op_search_books_ms` | 13.35 | 3.31 | 8.52 | 23.54 | 32.07 | 68.10 | 676.11 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 12.49 | 3.20 | 7.52 | 21.71 | 29.71 | 64.80 | 622.97 |
| `POST /api/public/login` | `op_login_ms` | 16151.78 | 12.24 | 16816.92 | 30382.50 | 31318.03 | 32601.71 | 34416.15 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 23.37 | 8.14 | 17.87 | 38.53 | 50.95 | 99.88 | 684.34 |
