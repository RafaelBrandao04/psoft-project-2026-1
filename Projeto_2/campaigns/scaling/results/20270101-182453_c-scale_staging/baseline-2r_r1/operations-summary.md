# Latência por Operação — `baseline-2r_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 1420.52 | 5.21 | 440.78 | 4547.84 | 6104.60 | 10808.13 | 18495.76 |
| `POST /api/books/search` | `op_search_books_ms` | 1548.19 | 7.11 | 490.61 | 4814.85 | 6361.96 | 12458.73 | 18369.25 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 1413.99 | 6.47 | 453.85 | 4503.28 | 5862.86 | 10777.37 | 18465.12 |
| `POST /api/public/login` | `op_login_ms` | 24336.54 | 472.76 | 30492.49 | 34167.82 | 35224.93 | 37510.13 | 39821.31 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 179.01 | 24.57 | 143.65 | 343.44 | 434.56 | 600.53 | 735.20 |
