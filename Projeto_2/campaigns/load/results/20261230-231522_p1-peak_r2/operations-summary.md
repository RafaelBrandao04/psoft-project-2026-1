# Latência por Operação — `20261230-231522_p1-peak_r2`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 4.79 | 2.37 | 3.14 | 5.27 | 8.03 | 49.17 | 92.12 |
| `POST /api/books/search` | `op_search_books_ms` | 5.72 | 2.74 | 3.76 | 6.07 | 12.30 | 52.21 | 87.56 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 4.59 | 2.38 | 3.25 | 5.01 | 5.96 | 49.72 | 82.91 |
| `POST /api/public/login` | `op_login_ms` | 112.01 | 79.13 | 90.36 | 144.14 | 198.27 | 462.15 | 745.56 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 6.84 | 3.36 | 4.81 | 8.32 | 23.88 | 31.03 | 61.77 |
