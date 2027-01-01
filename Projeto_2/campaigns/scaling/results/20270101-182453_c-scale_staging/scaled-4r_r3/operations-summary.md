# Latência por Operação — `scaled-4r_r3`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 96.91 | 3.67 | 57.98 | 227.11 | 320.56 | 542.51 | 1187.05 |
| `POST /api/books/search` | `op_search_books_ms` | 102.86 | 4.72 | 63.63 | 236.91 | 327.98 | 608.70 | 1151.36 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 92.87 | 4.12 | 55.38 | 217.31 | 311.84 | 515.26 | 887.96 |
| `POST /api/public/login` | `op_login_ms` | 1391.43 | 141.59 | 956.20 | 3266.59 | 3972.85 | 5182.54 | 7015.16 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 94.91 | 12.22 | 74.18 | 183.37 | 240.04 | 323.63 | 412.15 |
