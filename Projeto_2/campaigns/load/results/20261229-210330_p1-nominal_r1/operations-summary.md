# Latência por Operação — `20261229-210330_p1-nominal_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 14.50 | 3.48 | 7.32 | 55.56 | 66.86 | 76.25 | 275.64 |
| `POST /api/books/search` | `op_search_books_ms` | 8.41 | 4.19 | 7.55 | 10.49 | 11.85 | 20.48 | 144.33 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 6.95 | 3.96 | 6.48 | 9.52 | 10.69 | 12.03 | 37.31 |
| `POST /api/public/login` | `op_login_ms` | 386.88 | 77.84 | 351.23 | 824.90 | 1032.62 | 1222.52 | 1375.01 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 42.67 | 6.31 | 13.42 | 76.16 | 79.26 | 129.95 | 175.11 |
