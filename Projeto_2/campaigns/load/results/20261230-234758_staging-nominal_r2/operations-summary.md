# Latência por Operação — `20261230-234758_staging-nominal_r2`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 8.95 | 4.10 | 7.75 | 13.04 | 16.51 | 28.03 | 67.91 |
| `POST /api/books/search` | `op_search_books_ms` | 11.19 | 5.26 | 9.27 | 16.86 | 23.72 | 45.28 | 94.22 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 10.64 | 4.77 | 8.21 | 15.83 | 21.51 | 54.71 | 83.10 |
| `POST /api/public/login` | `op_login_ms` | 135.86 | 78.54 | 120.80 | 194.55 | 220.45 | 286.21 | 335.36 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 28.78 | 15.30 | 26.09 | 48.02 | 55.25 | 70.58 | 81.73 |
