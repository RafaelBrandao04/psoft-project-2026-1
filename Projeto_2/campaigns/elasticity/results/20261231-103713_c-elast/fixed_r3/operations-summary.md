# Latência por Operação — `fixed_r3`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 11.84 | 3.08 | 7.96 | 19.91 | 27.28 | 60.18 | 758.52 |
| `POST /api/books/search` | `op_search_books_ms` | 12.56 | 3.79 | 8.95 | 20.80 | 28.39 | 59.04 | 748.05 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 11.58 | 3.14 | 7.72 | 18.67 | 25.28 | 61.75 | 752.81 |
| `POST /api/public/login` | `op_login_ms` | 18176.41 | 71.52 | 20322.61 | 33084.54 | 33767.85 | 34736.47 | 36051.28 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 21.74 | 7.77 | 17.66 | 33.75 | 44.81 | 84.89 | 197.93 |
