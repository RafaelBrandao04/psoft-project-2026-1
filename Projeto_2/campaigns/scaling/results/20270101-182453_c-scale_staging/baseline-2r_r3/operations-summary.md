# Latência por Operação — `baseline-2r_r3`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 57.87 | 3.31 | 25.30 | 113.18 | 214.24 | 673.43 | 1588.18 |
| `POST /api/books/search` | `op_search_books_ms` | 59.95 | 3.94 | 26.61 | 121.37 | 217.60 | 647.05 | 1579.40 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 54.90 | 3.73 | 22.85 | 109.79 | 215.37 | 593.23 | 1160.45 |
| `POST /api/public/login` | `op_login_ms` | 22455.50 | 710.77 | 26896.65 | 32125.36 | 32627.66 | 33673.06 | 34583.30 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 74.28 | 12.47 | 54.00 | 131.58 | 172.20 | 477.04 | 723.94 |
