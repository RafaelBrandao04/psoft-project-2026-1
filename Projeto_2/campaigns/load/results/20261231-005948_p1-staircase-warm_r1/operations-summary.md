# Latência por Operação — `20261231-005948_p1-staircase-warm_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 16853.37 | 3.11 | 22052.16 | 30287.18 | 32335.26 | 37282.54 | 54751.39 |
| `POST /api/books/search` | `op_search_books_ms` | 17204.39 | 3.87 | 22262.02 | 30773.63 | 33008.51 | 38147.33 | 53162.30 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 17164.63 | 3.30 | 22273.98 | 30588.23 | 32290.61 | 36360.41 | 48774.44 |
| `POST /api/public/login` | `op_login_ms` | 18521.43 | 83.09 | 24048.95 | 31867.85 | 34106.84 | 40217.40 | 49494.02 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 2840.14 | 4.89 | 46.47 | 10805.05 | 24569.97 | 33423.96 | 39146.52 |
