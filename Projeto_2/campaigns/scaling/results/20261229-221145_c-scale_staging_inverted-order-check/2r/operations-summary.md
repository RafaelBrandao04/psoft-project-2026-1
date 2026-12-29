# Latência por Operação — `inv-2r`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 24.69 | 3.20 | 14.91 | 50.79 | 75.15 | 166.78 | 544.76 |
| `POST /api/books/search` | `op_search_books_ms` | 25.40 | 3.76 | 15.58 | 51.92 | 75.22 | 161.07 | 472.99 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 23.34 | 3.27 | 13.84 | 49.56 | 73.13 | 138.69 | 410.80 |
| `POST /api/public/login` | `op_login_ms` | 11788.80 | 601.29 | 11778.23 | 19869.47 | 20789.75 | 30066.69 | 30759.72 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 40.94 | 8.74 | 31.92 | 78.21 | 103.83 | 163.45 | 186.99 |
