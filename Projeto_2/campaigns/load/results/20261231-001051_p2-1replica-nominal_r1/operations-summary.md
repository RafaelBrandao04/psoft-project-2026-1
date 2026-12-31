# Latência por Operação — `20261231-001051_p2-1replica-nominal_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 6.83 | 3.44 | 6.17 | 9.24 | 10.28 | 21.15 | 55.40 |
| `POST /api/books/search` | `op_search_books_ms` | 7.66 | 4.08 | 6.83 | 9.98 | 11.86 | 29.84 | 79.17 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 6.71 | 3.65 | 5.56 | 9.31 | 12.20 | 30.70 | 54.29 |
| `POST /api/public/login` | `op_login_ms` | 105.65 | 74.97 | 97.13 | 139.28 | 158.86 | 204.81 | 275.55 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 18.65 | 12.51 | 17.64 | 24.99 | 26.36 | 29.78 | 32.21 |
