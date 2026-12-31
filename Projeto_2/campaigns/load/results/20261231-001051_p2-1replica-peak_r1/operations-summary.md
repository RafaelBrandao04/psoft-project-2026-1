# Latência por Operação — `20261231-001051_p2-1replica-peak_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 6.10 | 3.25 | 5.04 | 8.68 | 11.45 | 24.81 | 124.45 |
| `POST /api/books/search` | `op_search_books_ms` | 7.12 | 3.80 | 5.94 | 9.66 | 12.24 | 27.41 | 144.16 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 6.55 | 3.57 | 5.50 | 9.50 | 12.25 | 23.25 | 86.94 |
| `POST /api/public/login` | `op_login_ms` | 121.34 | 79.73 | 106.57 | 159.63 | 197.82 | 408.38 | 505.76 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 22.41 | 9.18 | 16.16 | 29.97 | 42.46 | 144.28 | 288.73 |
