# Latência por Operação — `20261230-231522_p1-peak_r3`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 6.59 | 1.45 | 3.12 | 6.27 | 22.84 | 79.62 | 300.35 |
| `POST /api/books/search` | `op_search_books_ms` | 7.16 | 2.74 | 3.59 | 6.78 | 25.96 | 77.96 | 257.61 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 6.56 | 2.45 | 3.16 | 6.27 | 21.36 | 79.92 | 221.90 |
| `POST /api/public/login` | `op_login_ms` | 134.73 | 79.43 | 85.92 | 200.15 | 455.26 | 945.33 | 1248.41 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 9.04 | 3.45 | 4.36 | 12.32 | 50.64 | 78.67 | 92.07 |
