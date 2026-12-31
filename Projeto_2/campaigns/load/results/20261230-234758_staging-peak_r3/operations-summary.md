# Latência por Operação — `20261230-234758_staging-peak_r3`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 7.76 | 3.31 | 6.22 | 12.61 | 17.69 | 31.41 | 87.06 |
| `POST /api/books/search` | `op_search_books_ms` | 9.13 | 4.05 | 7.22 | 14.37 | 19.02 | 40.68 | 96.47 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 8.51 | 3.71 | 6.76 | 13.45 | 17.47 | 39.68 | 122.45 |
| `POST /api/public/login` | `op_login_ms` | 140.35 | 81.62 | 131.88 | 196.04 | 253.59 | 324.86 | 430.81 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 27.93 | 10.91 | 19.94 | 47.30 | 61.45 | 182.95 | 249.17 |
