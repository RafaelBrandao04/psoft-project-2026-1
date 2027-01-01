# Latência por Operação — `baseline-2r_r2`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 114.93 | 4.15 | 59.34 | 242.21 | 399.84 | 1042.46 | 2679.29 |
| `POST /api/books/search` | `op_search_books_ms` | 123.56 | 5.13 | 62.71 | 264.19 | 440.69 | 1150.30 | 2236.75 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 110.29 | 4.71 | 54.64 | 237.44 | 405.79 | 983.42 | 2011.48 |
| `POST /api/public/login` | `op_login_ms` | 24343.89 | 412.58 | 30166.12 | 32631.68 | 33069.46 | 34110.81 | 35245.72 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 118.45 | 18.15 | 84.72 | 190.23 | 269.28 | 454.88 | 3364.96 |
