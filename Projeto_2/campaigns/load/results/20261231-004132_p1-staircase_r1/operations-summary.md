# Latência por Operação — `20261231-004132_p1-staircase_r1`

| Operação | Métrica | média (ms) | mín (ms) | p50 (ms) | p90 (ms) | p95 (ms) | p99 (ms) | máx (ms) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| `GET /api/books/{isbn}` | `op_get_book_ms` | 22336.30 | 8.73 | 25662.62 | 34198.28 | 36983.62 | 42327.05 | 55172.79 |
| `POST /api/books/search` | `op_search_books_ms` | 22734.75 | 13.61 | 25968.33 | 34376.61 | 37027.39 | 42309.69 | 55289.25 |
| `GET /api/authors?name=...` | `op_get_author_ms` | 22392.26 | 10.55 | 25498.77 | 33962.66 | 37035.82 | 42720.64 | 52186.46 |
| `POST /api/public/login` | `op_login_ms` | 24414.51 | 1098.79 | 27723.72 | 36535.74 | 39369.65 | 43849.38 | 50980.02 |
| `PATCH /api/books/{WRITE_ISBN} (QA-PERF-02)` | `op_write_book_ms` | 16203.91 | 220.28 | 11863.74 | 36245.88 | 38841.13 | 40468.49 | 40875.33 |
