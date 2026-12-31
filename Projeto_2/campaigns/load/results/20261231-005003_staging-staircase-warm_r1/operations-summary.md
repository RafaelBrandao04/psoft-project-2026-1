# Latência por Operação — `20261231-005003_staging-staircase-warm_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 200.98 | 4.32 | 109.52 | 521.66 | 683.07 | 1080.13 | 2529.96 |
| `POST /api/books/search` | `op_search_books_ms` | 218.88 | 5.32 | 120.09 | 568.87 | 740.87 | 1154.10 | 2735.61 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 197.47 | 4.73 | 103.47 | 515.35 | 679.64 | 1085.51 | 2401.47 |
| `POST /api/public/login` | `op_login_ms` | 20035.27 | 9.22 | 30245.82 | 36155.91 | 37657.90 | 39816.99 | 42583.15 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 170.32 | 19.92 | 133.39 | 315.16 | 402.70 | 832.73 | 2681.44 |
