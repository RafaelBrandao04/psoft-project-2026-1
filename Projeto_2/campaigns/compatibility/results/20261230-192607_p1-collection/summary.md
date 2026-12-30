# 20261230-192607_p1-collection

- Collection: `Projeto_1/Docs/ARQSOFT/Postman/new/Psoft-G1.postman_collection.json`, 47 requests; pause between P2 requests: 0 ms
- Same status, tests passed and P1 structure kept: **43 of 47**
- Tests of the collection failed: P1 0, P2 1
- P2 images: `ghcr.io/rafaelbrandao04/lms-authnusers:0.0.1-SNAPSHOT-fe3eee9`, `ghcr.io/rafaelbrandao04/lms-lendings:0.0.1-SNAPSHOT-3b8ef42`, `lms-books-local:2.0.2-order`, `lms-readers-local:0.0.1-isodate`

| Request | P1 | P2 | Difference |
|---|---:|---:|---|
| GetBookSuggestionsForReader `GET /api/books/suggestions` | 404 | 200 | status |
| GetBookByIsbn `GET /api/books/9780132350884` | 200 | 404 | OK |
| GetTop5ReadersByGenre `GET /api/readers/top5ByGenre` | 200 | 200 | items.readerView.birthDate: text -> date |
| GetTop5Readers `GET /api/readers/top5` | 200 | 200 | items.birthDate: text -> date |
