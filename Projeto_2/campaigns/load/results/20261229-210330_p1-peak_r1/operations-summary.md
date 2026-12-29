# Latência por Operação — `20261229-210330_p1-peak_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 71.21 | 2.60 | 58.40 | 161.07 | 197.10 | 291.72 | 542.24 |
| `POST /api/books/search` | `op_search_books_ms` | 7.93 | 3.14 | 4.42 | 10.94 | 31.68 | 66.04 | 93.58 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 4.42 | 2.66 | 3.86 | 5.24 | 6.14 | 18.42 | 36.18 |
| `POST /api/public/login` | `op_login_ms` | 698.33 | 171.21 | 723.58 | 918.64 | 987.13 | 1097.97 | 1186.65 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 78.34 | 3.89 | 35.73 | 203.82 | 262.85 | 305.25 | 365.53 |
