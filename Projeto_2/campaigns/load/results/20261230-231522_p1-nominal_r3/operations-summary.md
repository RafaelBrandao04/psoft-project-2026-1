# Latência por Operação — `20261230-231522_p1-nominal_r3`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 4.60 | 1.59 | 4.05 | 6.67 | 7.09 | 9.16 | 43.85 |
| `POST /api/books/search` | `op_search_books_ms` | 5.55 | 3.33 | 4.70 | 7.35 | 8.13 | 20.29 | 49.25 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 4.84 | 2.74 | 3.91 | 5.74 | 7.07 | 32.71 | 53.71 |
| `POST /api/public/login` | `op_login_ms` | 95.59 | 78.66 | 86.38 | 119.61 | 140.29 | 194.43 | 235.16 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 6.39 | 4.34 | 5.99 | 8.42 | 9.61 | 10.64 | 10.98 |
