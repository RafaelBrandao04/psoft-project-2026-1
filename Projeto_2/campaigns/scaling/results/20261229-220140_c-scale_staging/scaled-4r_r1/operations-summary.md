# Latência por Operação — `scaled-4r_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 47.39 | 3.28 | 22.18 | 99.89 | 156.72 | 487.35 | 1032.70 |
| `POST /api/books/search` | `op_search_books_ms` | 49.78 | 1.17 | 23.82 | 108.00 | 162.29 | 476.80 | 949.68 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 45.01 | 0.27 | 19.67 | 95.18 | 149.45 | 450.69 | 933.58 |
| `POST /api/public/login` | `op_login_ms` | 585.03 | 99.24 | 442.16 | 1211.36 | 1545.21 | 2298.42 | 4580.49 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 59.30 | 9.55 | 41.66 | 111.40 | 145.19 | 327.86 | 785.07 |
