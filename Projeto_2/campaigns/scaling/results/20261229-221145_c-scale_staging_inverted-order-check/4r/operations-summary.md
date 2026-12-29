# Latência por Operação — `inv-4r`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 128.67 | 3.52 | 28.69 | 217.02 | 533.91 | 2162.19 | 4789.33 |
| `POST /api/books/search` | `op_search_books_ms` | 133.54 | 4.49 | 30.30 | 216.16 | 585.08 | 2185.00 | 4269.89 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 127.12 | 2.25 | 26.28 | 215.75 | 586.39 | 2161.89 | 4791.30 |
| `POST /api/public/login` | `op_login_ms` | 1264.86 | 121.26 | 560.40 | 3798.76 | 4951.45 | 6391.93 | 7352.74 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 73.22 | 11.53 | 47.10 | 126.36 | 198.99 | 502.09 | 1171.30 |
