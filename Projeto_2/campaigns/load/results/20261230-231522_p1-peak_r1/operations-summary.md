# Latência por Operação — `20261230-231522_p1-peak_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 4.77 | 2.42 | 3.20 | 5.21 | 9.39 | 44.96 | 85.59 |
| `POST /api/books/search` | `op_search_books_ms` | 5.83 | 1.99 | 3.93 | 6.42 | 12.56 | 50.54 | 76.07 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 4.67 | 2.57 | 3.38 | 5.34 | 6.35 | 41.63 | 78.39 |
| `POST /api/public/login` | `op_login_ms` | 109.67 | 80.04 | 89.90 | 158.43 | 222.28 | 339.98 | 572.68 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 6.92 | 3.56 | 5.08 | 14.35 | 16.06 | 34.52 | 50.17 |
