# Latência por Operação — `elastic_r2`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 96.02 | 3.04 | 35.03 | 267.79 | 398.97 | 723.67 | 2661.94 |
| `POST /api/books/search` | `op_search_books_ms` | 101.74 | 3.02 | 36.82 | 281.97 | 413.22 | 765.82 | 2596.90 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 93.10 | 3.36 | 32.76 | 254.46 | 380.52 | 699.43 | 1632.39 |
| `POST /api/public/login` | `op_login_ms` | 21119.27 | 73.56 | 30394.56 | 33839.47 | 34740.23 | 36128.41 | 38492.31 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 69.56 | 9.09 | 44.88 | 155.97 | 221.17 | 311.55 | 561.34 |
