# Latência por Operação — `scaled-4r_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 104.23 | 3.63 | 55.57 | 230.38 | 366.22 | 836.56 | 1713.48 |
| `POST /api/books/search` | `op_search_books_ms` | 110.49 | 4.90 | 59.33 | 254.54 | 407.61 | 854.55 | 1896.13 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 102.27 | 4.35 | 51.24 | 230.89 | 400.63 | 872.51 | 1376.63 |
| `POST /api/public/login` | `op_login_ms` | 2008.92 | 161.17 | 1426.11 | 4657.88 | 5422.98 | 6716.43 | 9492.80 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 98.80 | 13.71 | 72.42 | 193.55 | 237.80 | 487.11 | 741.51 |
