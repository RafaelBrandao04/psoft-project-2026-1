# Latência por Operação — `staircase_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 8.68 | 3.41 | 5.73 | 12.28 | 20.38 | 60.53 | 515.32 |
| `POST /api/books/search` | `op_search_books_ms` | 10.07 | 4.26 | 6.92 | 14.40 | 21.99 | 64.00 | 415.89 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 8.74 | 3.87 | 6.19 | 12.36 | 18.97 | 57.98 | 358.11 |
| `POST /api/public/login` | `op_login_ms` | 106.84 | 72.50 | 89.68 | 152.26 | 192.04 | 354.30 | 550.17 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 22.86 | 8.75 | 18.41 | 37.58 | 48.03 | 73.19 | 231.39 |
