# Latência por Operação — `20261231-015151_staging-staircase-warm_r2`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 245.56 | 4.30 | 142.85 | 588.73 | 839.78 | 1488.02 | 3280.55 |
| `POST /api/books/search` | `op_search_books_ms` | 265.88 | 5.65 | 153.62 | 648.39 | 900.03 | 1566.43 | 3472.17 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 244.99 | 0.08 | 142.27 | 602.47 | 859.20 | 1418.27 | 2928.45 |
| `POST /api/public/login` | `op_login_ms` | 21991.65 | 4.79 | 30472.46 | 35938.13 | 36851.46 | 38865.49 | 40453.00 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 152.93 | 17.43 | 129.86 | 282.95 | 368.30 | 527.25 | 995.53 |
