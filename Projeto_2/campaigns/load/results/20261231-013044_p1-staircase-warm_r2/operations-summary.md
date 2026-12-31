# Latência por Operação — `20261231-013044_p1-staircase-warm_r2`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 16906.85 | 4.67 | 21185.17 | 28694.61 | 30882.16 | 36091.36 | 48681.29 |
| `POST /api/books/search` | `op_search_books_ms` | 17351.33 | 6.30 | 21494.44 | 28981.51 | 31195.97 | 35080.94 | 46690.27 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 17134.52 | 5.83 | 21300.15 | 29111.80 | 31391.19 | 35750.59 | 42472.54 |
| `POST /api/public/login` | `op_login_ms` | 18534.12 | 108.46 | 22993.90 | 30677.98 | 32817.29 | 37381.39 | 44082.99 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 4801.68 | 13.26 | 557.36 | 21533.68 | 26534.86 | 30884.11 | 32887.61 |
