# Latência por Operação — `baseline-2r_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 17.47 | 3.13 | 9.28 | 31.71 | 46.97 | 157.88 | 669.44 |
| `POST /api/books/search` | `op_search_books_ms` | 19.55 | 3.69 | 10.59 | 35.31 | 49.58 | 159.76 | 750.62 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 16.87 | 3.60 | 9.35 | 30.20 | 43.85 | 154.95 | 528.18 |
| `POST /api/public/login` | `op_login_ms` | 732.98 | 97.39 | 447.09 | 1739.26 | 2235.58 | 3255.15 | 4608.86 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 31.20 | 8.75 | 22.70 | 55.60 | 72.15 | 137.36 | 350.41 |
