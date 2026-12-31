# Latência por Operação — `20261231-001051_p2-1replica-nominal_r2`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 6.97 | 3.42 | 6.13 | 9.16 | 11.11 | 26.62 | 75.84 |
| `POST /api/books/search` | `op_search_books_ms` | 7.32 | 4.01 | 6.78 | 10.06 | 11.88 | 16.39 | 31.44 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 6.64 | 3.79 | 5.60 | 8.99 | 13.28 | 22.44 | 50.88 |
| `POST /api/public/login` | `op_login_ms` | 110.90 | 73.65 | 102.03 | 150.00 | 182.18 | 206.06 | 226.06 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 19.39 | 11.32 | 19.31 | 25.00 | 25.81 | 27.30 | 27.62 |
