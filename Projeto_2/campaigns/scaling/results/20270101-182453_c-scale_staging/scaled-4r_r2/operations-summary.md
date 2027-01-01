# Latência por Operação — `scaled-4r_r2`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 97.27 | 3.81 | 55.82 | 220.71 | 309.71 | 648.23 | 1445.64 |
| `POST /api/books/search` | `op_search_books_ms` | 101.17 | 5.01 | 59.50 | 230.07 | 317.14 | 632.42 | 1684.55 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 93.48 | 4.29 | 54.05 | 202.16 | 298.73 | 641.86 | 1335.88 |
| `POST /api/public/login` | `op_login_ms` | 1455.87 | 131.35 | 1118.22 | 2995.95 | 3559.45 | 4816.08 | 6700.65 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 98.07 | 12.80 | 74.60 | 178.91 | 226.26 | 378.35 | 1145.24 |
