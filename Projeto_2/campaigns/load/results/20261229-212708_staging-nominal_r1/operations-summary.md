# Latência por Operação — `20261229-212708_staging-nominal_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 17.05 | 3.27 | 9.43 | 37.39 | 54.16 | 110.71 | 210.74 |
| `POST /api/books/search` | `op_search_books_ms` | 15.24 | 4.24 | 10.69 | 26.97 | 39.39 | 82.32 | 129.55 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 15.81 | 4.01 | 10.32 | 31.88 | 51.68 | 88.06 | 97.44 |
| `POST /api/public/login` | `op_login_ms` | 609.09 | 127.30 | 581.59 | 959.91 | 1052.56 | 1226.70 | 1363.93 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 57.94 | 12.81 | 46.02 | 106.85 | 130.50 | 213.16 | 244.93 |
