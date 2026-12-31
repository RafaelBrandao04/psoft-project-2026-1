# Latência por Operação — `staircase_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 14.79 | 3.20 | 7.79 | 29.42 | 44.48 | 106.19 | 601.75 |
| `POST /api/books/search` | `op_search_books_ms` | 16.69 | 2.81 | 9.30 | 32.35 | 50.43 | 110.65 | 475.51 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 14.36 | 3.67 | 7.90 | 26.54 | 41.81 | 95.97 | 490.30 |
| `POST /api/public/login` | `op_login_ms` | 446.47 | 80.60 | 231.22 | 1086.96 | 1636.73 | 2390.74 | 3026.42 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 34.76 | 12.95 | 27.85 | 56.80 | 75.23 | 126.90 | 196.86 |
