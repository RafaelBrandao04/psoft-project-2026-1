# Latência por Operação — `20261231-001051_p2-1replica-nominal_r3`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 7.28 | 3.39 | 6.20 | 9.57 | 12.58 | 34.04 | 66.26 |
| `POST /api/books/search` | `op_search_books_ms` | 7.56 | 4.05 | 6.66 | 10.40 | 13.14 | 26.41 | 37.69 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 6.82 | 3.77 | 5.66 | 9.62 | 13.33 | 24.11 | 54.09 |
| `POST /api/public/login` | `op_login_ms` | 112.54 | 74.41 | 101.98 | 154.25 | 172.63 | 239.71 | 290.85 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 19.82 | 10.63 | 18.13 | 29.52 | 33.04 | 36.52 | 37.19 |
