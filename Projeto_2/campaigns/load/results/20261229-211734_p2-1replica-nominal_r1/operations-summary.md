# Latência por Operação — `20261229-211734_p2-1replica-nominal_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 12.76 | 4.39 | 9.26 | 22.82 | 31.28 | 64.21 | 118.25 |
| `POST /api/books/search` | `op_search_books_ms` | 13.79 | 5.44 | 10.53 | 22.43 | 33.81 | 65.50 | 98.99 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 9.91 | 4.66 | 8.30 | 14.71 | 20.93 | 37.70 | 51.79 |
| `POST /api/public/login` | `op_login_ms` | 879.51 | 82.19 | 907.70 | 1381.11 | 1461.81 | 1584.29 | 1611.19 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 51.63 | 17.86 | 31.61 | 57.40 | 78.13 | 456.47 | 731.63 |
