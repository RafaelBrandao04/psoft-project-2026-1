# Latência por Operação — `20261231-001051_p2-1replica-peak_r2`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 6.21 | 3.22 | 4.94 | 8.81 | 11.38 | 32.03 | 119.07 |
| `POST /api/books/search` | `op_search_books_ms` | 7.07 | 3.67 | 5.88 | 9.99 | 12.83 | 27.03 | 99.20 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 6.22 | 3.46 | 5.25 | 8.30 | 11.02 | 23.40 | 94.54 |
| `POST /api/public/login` | `op_login_ms` | 114.53 | 78.81 | 101.42 | 160.56 | 174.03 | 257.29 | 427.36 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 18.32 | 9.21 | 14.82 | 28.60 | 36.76 | 72.12 | 119.60 |
