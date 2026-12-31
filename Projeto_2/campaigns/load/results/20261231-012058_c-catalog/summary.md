# C-CATALOG: pesquisa num catálogo grande

5012 livros em cada base. 3 repetições de 6 filtros × 200 pedidos, depois de 50 de aquecimento. Tempos em ms.

| Base de dados | `p50` mediana | `p95` mediana (mín.–máx.) |
|---|---:|---:|
| MongoDB | 0.82 | 1.87 (1.58–1.91) |
| PostgreSQL, índices equivalentes | 0.56 | 1.72 (1.66–2.06) |
| PostgreSQL, índices do serviço | 4.99 | 11.13 (10.09–12.03) |

| `p95` mediana por filtro | MongoDB | PostgreSQL, índices equivalentes | PostgreSQL, índices do serviço |
|---|---:|---:|---:|
| `genre=Infantil` | 1.28 | 0.70 | 12.13 |
| `genre=Fantasia` | 1.87 | 0.70 | 8.18 |
| `genre=Thriller` | 1.48 | 1.17 | 10.21 |
| `title=O ` | 0.85 | 3.11 | 10.36 |
| `authorName=Manuel` | 1.55 | 1.34 | 12.59 |
| `authorName=J R R` | 1.33 | 0.87 | 11.72 |

**Regra do protocolo (índices equivalentes):** empate. Com os índices que o serviço cria: o MongoDB ganha.
