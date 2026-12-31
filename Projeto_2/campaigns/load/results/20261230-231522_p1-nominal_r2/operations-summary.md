# Latência por Operação — `20261230-231522_p1-nominal_r2`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 4.85 | 3.19 | 4.23 | 6.94 | 7.44 | 9.23 | 31.97 |
| `POST /api/books/search` | `op_search_books_ms` | 5.72 | 3.92 | 5.07 | 8.06 | 8.64 | 10.30 | 38.76 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 5.00 | 3.41 | 4.30 | 5.92 | 7.41 | 17.92 | 57.63 |
| `POST /api/public/login` | `op_login_ms` | 91.37 | 78.36 | 86.57 | 101.82 | 117.88 | 153.36 | 249.54 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 6.94 | 4.79 | 6.37 | 9.70 | 10.34 | 11.92 | 12.52 |
