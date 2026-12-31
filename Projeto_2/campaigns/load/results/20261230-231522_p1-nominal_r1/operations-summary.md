# Latência por Operação — `20261230-231522_p1-nominal_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 6.72 | 3.55 | 6.41 | 8.73 | 9.83 | 14.21 | 66.06 |
| `POST /api/books/search` | `op_search_books_ms` | 8.41 | 4.42 | 7.65 | 11.07 | 12.48 | 21.91 | 120.95 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 6.35 | 3.57 | 5.39 | 7.89 | 9.97 | 35.77 | 60.11 |
| `POST /api/public/login` | `op_login_ms` | 89.90 | 78.22 | 84.74 | 106.80 | 123.57 | 153.65 | 163.81 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 10.16 | 5.19 | 8.65 | 11.26 | 13.69 | 47.97 | 72.58 |
