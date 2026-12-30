# Latência por Operação — `elastic_r2`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 73.83 | 4.10 | 24.62 | 203.36 | 315.31 | 629.56 | 2094.55 |
| `POST /api/books/search` | `op_search_books_ms` | 76.75 | 4.75 | 26.47 | 211.38 | 327.37 | 640.51 | 1905.16 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 71.55 | 4.47 | 23.12 | 191.29 | 301.32 | 619.40 | 1632.29 |
| `POST /api/public/login` | `op_login_ms` | 18668.96 | 92.56 | 22575.61 | 31430.10 | 32133.82 | 33846.96 | 37913.38 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 73.99 | 13.81 | 44.42 | 167.08 | 218.91 | 376.54 | 1011.10 |
