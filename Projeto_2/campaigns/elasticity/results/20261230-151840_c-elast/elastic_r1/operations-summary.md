# Latência por Operação — `elastic_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 50.89 | 2.82 | 13.55 | 131.16 | 231.54 | 519.86 | 1682.13 |
| `POST /api/books/search` | `op_search_books_ms` | 52.35 | 3.45 | 14.59 | 133.70 | 237.26 | 518.46 | 1470.34 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 49.91 | 3.11 | 13.08 | 125.45 | 220.40 | 544.80 | 1371.86 |
| `POST /api/public/login` | `op_login_ms` | 5859.09 | 68.06 | 1817.83 | 19773.10 | 22243.79 | 30154.71 | 33053.80 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 57.65 | 9.62 | 33.35 | 128.82 | 186.90 | 315.45 | 1138.03 |
