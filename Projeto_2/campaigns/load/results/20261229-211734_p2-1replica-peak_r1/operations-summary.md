# Latência por Operação — `20261229-211734_p2-1replica-peak_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 11.98 | 3.70 | 8.15 | 22.01 | 30.61 | 62.73 | 195.47 |
| `POST /api/books/search` | `op_search_books_ms` | 16.06 | 4.49 | 10.35 | 33.46 | 46.76 | 81.26 | 135.11 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 14.92 | 3.94 | 8.47 | 28.18 | 45.60 | 98.34 | 200.96 |
| `POST /api/public/login` | `op_login_ms` | 2322.02 | 371.06 | 1627.08 | 4538.77 | 4915.31 | 5855.02 | 6902.23 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 40.69 | 12.00 | 29.46 | 61.55 | 84.51 | 143.17 | 814.79 |
