# Latência por Operação — `20261230-234758_staging-peak_r2`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 7.99 | 3.44 | 6.16 | 13.16 | 18.79 | 39.33 | 124.40 |
| `POST /api/books/search` | `op_search_books_ms` | 8.94 | 2.54 | 7.33 | 14.41 | 18.63 | 33.59 | 96.42 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 7.91 | 3.79 | 6.55 | 12.20 | 17.28 | 31.61 | 58.65 |
| `POST /api/public/login` | `op_login_ms` | 133.05 | 81.13 | 126.89 | 182.84 | 217.31 | 292.37 | 328.64 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 27.08 | 11.16 | 22.17 | 48.01 | 55.43 | 113.00 | 134.55 |
