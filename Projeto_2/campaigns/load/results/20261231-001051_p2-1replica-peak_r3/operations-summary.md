# Latência por Operação — `20261231-001051_p2-1replica-peak_r3`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 6.23 | 3.20 | 4.97 | 9.51 | 12.74 | 27.48 | 111.86 |
| `POST /api/books/search` | `op_search_books_ms` | 7.02 | 3.80 | 5.85 | 10.30 | 13.48 | 24.91 | 77.69 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 6.37 | 3.45 | 5.24 | 8.92 | 11.85 | 26.75 | 96.19 |
| `POST /api/public/login` | `op_login_ms` | 116.43 | 78.45 | 103.34 | 161.26 | 180.93 | 305.83 | 386.95 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 18.27 | 8.64 | 13.68 | 27.04 | 35.78 | 77.26 | 212.97 |
