# Latência por Operação — `baseline-2r_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 7.45 | 1.87 | 5.91 | 12.31 | 16.65 | 33.35 | 62.69 |
| `POST /api/books/search` | `op_search_books_ms` | 8.65 | 3.92 | 7.07 | 13.29 | 18.86 | 35.83 | 80.94 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 7.76 | 3.56 | 6.21 | 11.80 | 15.71 | 35.61 | 95.24 |
| `POST /api/public/login` | `op_login_ms` | 133.10 | 78.97 | 124.47 | 187.11 | 223.24 | 290.41 | 396.49 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 22.54 | 8.58 | 20.23 | 33.46 | 48.03 | 65.69 | 90.04 |
