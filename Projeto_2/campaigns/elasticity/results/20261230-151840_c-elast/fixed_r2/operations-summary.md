# Latência por Operação — `fixed_r2`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 11.30 | 2.96 | 8.25 | 19.19 | 25.63 | 60.64 | 174.43 |
| `POST /api/books/search` | `op_search_books_ms` | 12.18 | 4.06 | 9.14 | 19.96 | 26.41 | 60.07 | 218.12 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 10.96 | 3.72 | 7.75 | 18.74 | 24.98 | 57.25 | 190.03 |
| `POST /api/public/login` | `op_login_ms` | 8710.21 | 90.70 | 8984.14 | 16603.98 | 17600.90 | 28913.51 | 31762.03 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 25.56 | 10.25 | 21.45 | 37.40 | 50.27 | 96.48 | 387.79 |
