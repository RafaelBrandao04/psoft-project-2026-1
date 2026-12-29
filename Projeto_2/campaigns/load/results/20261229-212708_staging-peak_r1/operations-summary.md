# Latência por Operação — `20261229-212708_staging-peak_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 16.87 | 2.98 | 10.61 | 34.30 | 49.24 | 102.96 | 212.39 |
| `POST /api/books/search` | `op_search_books_ms` | 17.13 | 3.94 | 11.59 | 34.38 | 47.61 | 90.74 | 159.02 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 12.35 | 3.68 | 9.56 | 22.98 | 28.82 | 43.44 | 111.27 |
| `POST /api/public/login` | `op_login_ms` | 613.99 | 182.54 | 602.41 | 836.57 | 921.31 | 1088.55 | 1232.43 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 60.35 | 10.87 | 34.50 | 94.17 | 123.13 | 591.76 | 732.16 |
