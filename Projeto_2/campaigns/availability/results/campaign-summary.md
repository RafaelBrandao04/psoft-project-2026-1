# Campanha de disponibilidade: resumo gerado por `aggregate.py`

Falhas por operação: pedidos falhados / pedidos, da injeção até o sistema estar completo e sem erros.

## Execuções oficiais (protocolo `v1.0-frozen`, cópia do Staging, com o `lms-lendings`)

| Execução | Janela (s) | Erro total (%) | Leituras do catálogo | Criação de livros | Leitores | Login | Empréstimos | Instantes desde a injeção (s) | Escritas confirmadas (livros · empréstimos) / perdidas | Critérios |
|---|---:|---:|---:|---:|---:|---:|---:|---|---:|---:|
| [`auth-down_r1`](20270101-014822_staging-auth-down_r1/summary.md) | 73.3 | 6.93 | 0 / 586 | 0 / 73 | 0 / 147 | 71 / 72 | 0 / 146 | `dependency_returning` 40.0, `dependency_back` 73.3 | 136 · 136 / 0 | 8/8 |
| [`auth-down_r2`](20270101-015209_staging-auth-down_r2/summary.md) | 75.0 | 6.86 | 0 / 600 | 0 / 75 | 0 / 150 | 72 / 74 | 0 / 150 | `dependency_returning` 40.5, `dependency_back` 75.0 | 138 · 138 / 0 | 8/8 |
| [`broker-down_r1`](20270101-014110_staging-broker-down_r1/summary.md) | 58.4 | 0.0 | 0 / 467 | 0 / 59 | 0 / 117 | 0 / 59 | 0 / 118 | `saga_requested` 5.6, `dependency_returning` 40.2, `dependency_back` 58.4, `saga_finished` 60.0 | 123 · 123 / 0 | 9/9 |
| [`broker-down_r2`](20270101-014444_staging-broker-down_r2/summary.md) | 52.2 | 0.0 | 0 / 418 | 0 / 52 | 0 / 105 | 0 / 52 | 0 / 104 | `saga_requested` 5.6, `dependency_returning` 40.2, `dependency_back` 52.2, `saga_finished` 63.5 | 128 · 128 / 0 | 9/9 |
| [`gateway-kill_r1`](20270101-013540_staging-gateway-kill_r1/summary.md) | 11.2 | 0.64 | 1 / 90 | 0 / 11 | 0 / 22 | 0 / 11 | 0 / 22 | `redundancy_restored` 11.2 | 74 · 74 / 0 | 8/8 |
| [`gateway-kill_r2`](20270101-013825_staging-gateway-kill_r2/summary.md) | 11.2 | 0.64 | 1 / 90 | 0 / 11 | 0 / 23 | 0 / 11 | 0 / 22 | `redundancy_restored` 11.2 | 74 · 74 / 0 | 8/8 |
| [`health-rollback_r1`](20270101-043956_staging-health-rollback_r1/summary.md) | 322.1 | 0.0 | 0 / 2576 | 0 / 322 | 0 / 644 | 0 / 322 | 0 / 644 | `fault_detected` 316.9, `recovered` 322.1 | 385 · 385 / 0 | 8/8 |
| [`health-rollback_r2`](20270101-044842_staging-health-rollback_r2/summary.md) | 321.6 | 0.0 | 0 / 2572 | 0 / 322 | 0 / 643 | 0 / 322 | 0 / 644 | `fault_detected` 316.4, `recovered` 321.6 | 385 · 385 / 0 | 8/8 |
| [`lendings-down_r1`](20270101-015558_staging-lendings-down_r1/summary.md) | 69.0 | 7.33 | 0 / 552 | 0 / 69 | 0 / 138 | 0 / 69 | 66 / 72 | `saga_requested` 6.0, `dependency_returning` 40.0, `dependency_back` 69.0, `rf3_finished` 69.3, `rf2_finished` 69.7, `rf3_settled` 71.8, `rf2_settled` 73.8 | 141 · 75 / 0 | 10/10 |
| [`lendings-down_r2`](20270101-015951_staging-lendings-down_r2/summary.md) | 69.3 | 7.32 | 0 / 554 | 0 / 69 | 0 / 138 | 0 / 69 | 66 / 72 | `saga_requested` 5.8, `dependency_returning` 40.3, `dependency_back` 69.3, `rf3_finished` 69.8, `rf2_finished` 70.1, `rf3_settled` 72.1, `rf2_settled` 74.2 | 139 · 73 / 0 | 10/10 |
| [`mongo-down_r1`](20270101-021109_staging-mongo-down_r1/summary.md) | 47.3 | 54.39 | 353 / 367 | 0 / 47 | 0 / 94 | 0 / 47 | 0 / 94 | `dependency_returning` 40.4, `dependency_back` 46.6, `read_model_rebuilt` 56.2, `outbox_drained` 56.6 | 120 · 120 / 0 | 10/10 |
| [`mongo-down_r2`](20270101-041859_staging-mongo-down_r2/summary.md) | 48.2 | 54.38 | 360 / 374 | 0 / 48 | 0 / 96 | 0 / 48 | 0 / 96 | `dependency_returning` 40.0, `dependency_back` 46.5, `read_model_rebuilt` 57.2, `outbox_drained` 57.5 | 121 · 121 / 0 | 10/10 |
| [`mongo-empty_r1`](20270101-042234_staging-mongo-empty_r1/summary.md) | 55.8 | 51.85 | 406 / 447 (dos quais 52 `4xx`) | 0 / 56 | 0 / 112 | 0 / 56 | 0 / 112 | `dependency_returning` 40.0, `dependency_back` 46.2, `read_model_rebuilt` 82.5, `outbox_drained` 82.8 | 146 · 146 / 0 | 8/10 |
| [`mongo-empty_r2`](20270101-042633_staging-mongo-empty_r2/summary.md) | 49.3 | 54.78 | 378 / 395 (dos quais 18 `4xx`) | 0 / 49 | 0 / 99 | 0 / 49 | 0 / 98 | `dependency_returning` 40.4, `dependency_back` 46.9, `read_model_rebuilt` 75.7, `outbox_drained` 75.9 | 139 · 139 / 0 | 8/10 |
| [`postgres-down_r1`](20270101-020343_staging-postgres-down_r1/summary.md) | 55.8 | 5.25 | 0 / 446 | 40 / 40 | 0 / 111 | 0 / 55 | 0 / 110 | `dependency_returning` 40.4, `dependency_back` 46.3 | 63 · 109 / 0 | 8/8 |
| [`postgres-down_r2`](20270101-020703_staging-postgres-down_r2/summary.md) | 46.2 | 4.69 | 0 / 369 | 30 / 40 | 0 / 92 | 0 / 46 | 0 / 92 | `dependency_returning` 40.4, `dependency_back` 46.2 | 73 · 109 / 0 | 8/8 |
| [`replica-kill-books-command_r1`](20270101-011654_staging-replica-kill-books-command_r1/summary.md) | 36.0 | 0.2 | 0 / 288 | 1 / 36 | 0 / 72 | 0 / 36 | 0 / 72 | `fault_detected` 2.3, `redundancy_restored` 36.0 | 98 · 99 / 0 | 7/9 |
| [`replica-kill-books-command_r2`](20270101-012006_staging-replica-kill-books-command_r2/summary.md) | 34.6 | 0.0 | 0 / 277 | 0 / 35 | 0 / 69 | 0 / 35 | 0 / 70 | `fault_detected` 1.0, `redundancy_restored` 34.6 | 98 · 98 / 0 | 8/9 |
| [`replica-kill-books-query_r1`](20270101-011037_staging-replica-kill-books-query_r1/summary.md) | 30.7 | 0.0 | 0 / 246 | 0 / 31 | 0 / 61 | 0 / 31 | 0 / 62 | `fault_detected` 1.0, `redundancy_restored` 30.7 | 94 · 94 / 0 | 8/9 |
| [`replica-kill-books-query_r2`](20270101-011350_staging-replica-kill-books-query_r2/summary.md) | 30.4 | 0.0 | 0 / 243 | 0 / 30 | 0 / 61 | 0 / 30 | 0 / 60 | `fault_detected` 2.0, `redundancy_restored` 30.4 | 93 · 93 / 0 | 8/9 |
| [`replica-kill-lendings_r1`](20270101-012931_staging-replica-kill-lendings_r1/summary.md) | 29.8 | 0.24 | 0 / 238 | 0 / 30 | 0 / 60 | 0 / 29 | 1 / 59 | `fault_detected` 1.2, `redundancy_restored` 29.8 | 93 · 93 / 0 | 8/9 |
| [`replica-kill-lendings_r2`](20270101-013236_staging-replica-kill-lendings_r2/summary.md) | 29.9 | 0.24 | 0 / 239 | 0 / 30 | 0 / 60 | 0 / 30 | 1 / 59 | `fault_detected` 1.5, `redundancy_restored` 29.9 | 93 · 92 / 0 | 8/9 |
| [`replica-kill-readers_r1`](20270101-012315_staging-replica-kill-readers_r1/summary.md) | 35.2 | 0.2 | 0 / 282 | 0 / 35 | 1 / 71 | 0 / 35 | 0 / 70 | `fault_detected` 1.5, `redundancy_restored` 35.2 | 98 · 98 / 0 | 7/9 |
| [`replica-kill-readers_r2`](20270101-012624_staging-replica-kill-readers_r2/summary.md) | 31.4 | 0.0 | 0 / 252 | 0 / 31 | 0 / 63 | 0 / 31 | 0 / 62 | `fault_detected` 0.5, `redundancy_restored` 31.4 | 94 · 94 / 0 | 8/9 |
| [`service-update_r1`](20270101-043025_staging-service-update_r1/summary.md) | 415.9 | 0.0 | 0 / 3327 | 0 / 416 | 0 / 831 | 0 / 416 | 0 / 832 | `update_finished` 415.9 | 479 · 479 / 0 | 8/8 |
| [`service-update_r2`](20270101-125848_staging-service-update_r2/summary.md) | 421.0 | 0.0 | 0 / 3368 | 0 / 421 | 0 / 842 | 0 / 421 | 0 / 842 | `update_finished` 421.0 | 484 · 484 / 0 | 8/8 |
| [`undetected-release_r1`](20270101-045641_staging-undetected-release_r1/summary.md) | 479.7 | 43.17 | 2899 / 3837 | 0 / 480 | 0 / 959 | 0 / 480 | 0 / 960 | `update_finished` 415.5, `operator_rollback` 435.5, `rollback_finished` 479.5 | 543 · 543 / 0 | 7/8 |
| [`undetected-release_r2`](20270101-124807_staging-undetected-release_r2/summary.md) | 483.7 | 43.36 | 2937 / 3869 | 0 / 484 | 0 / 968 | 0 / 484 | 0 / 968 | `update_finished` 414.9, `operator_rollback` 434.9, `rollback_finished` 483.7 | 547 · 547 / 0 | 7/8 |

**Critérios não cumpridos**

| Execução | Critério | Medido | Limite |
|---|---|---|---|
| `mongo-empty_r1` | read model rebuilt after MongoDB is back (s) | 36.3 | <= 25 (10 s to ask + 15 s to rebuild) |
| `mongo-empty_r1` | failed reads that were not a 503 | 52 | 0 |
| `mongo-empty_r2` | read model rebuilt after MongoDB is back (s) | 28.7 | <= 25 (10 s to ask + 15 s to rebuild) |
| `mongo-empty_r2` | failed reads that were not a 503 | 18 | 0 |
| `replica-kill-books-command_r1` | error rate of book_create (%) | 2.78 | <= 1 |
| `replica-kill-books-command_r1` | replica replaced (s) | 36.0 | <= 30 |
| `replica-kill-books-command_r2` | replica replaced (s) | 34.6 | <= 30 |
| `replica-kill-books-query_r1` | replica replaced (s) | 30.7 | <= 30 |
| `replica-kill-books-query_r2` | replica replaced (s) | 30.4 | <= 30 |
| `replica-kill-lendings_r1` | error rate of lending_write (%) | 1.69 | <= 1 |
| `replica-kill-lendings_r2` | error rate of lending_write (%) | 1.69 | <= 1 |
| `replica-kill-readers_r1` | error rate of readers_read (%) | 1.41 | <= 1 |
| `replica-kill-readers_r1` | replica replaced (s) | 35.2 | <= 30 |
| `replica-kill-readers_r2` | replica replaced (s) | 31.4 | <= 30 |
| `undetected-release_r1` | Swarm detects the broken version | completed | rollback_completed |
| `undetected-release_r2` | Swarm detects the broken version | completed | rollback_completed |

## Execuções preliminares (`stack.yml` da campanha, sem o `lms-lendings`)

O sufixo `before` indica a configuração anterior à campanha e `before-<alteração>` uma versão intermédia.

| Execução | Imagem do `lms-books` | Janela (s) | Erro total (%) | Leituras do catálogo | Criação de livros | Leitores | Login | Instantes desde a injeção (s) | Escritas confirmadas / perdidas | Critérios |
|---|---|---:|---:|---:|---:|---:|---:|---|---:|---:|
| [`auth-down_r1`](20261228-194201_auth-down_r1/summary.md) | `2.0.2-paged` | 60.8 | 8.37 | 0 / 486 | 0 / 61 | 0 / 121 | 61 / 61 | `dependency_returning` 39.9, `dependency_back` 60.8 | 123 / 0 | 5/5 |
| [`auth-down_r2`](20261228-194509_auth-down_r2/summary.md) | `2.0.2-paged` | 57.4 | 8.41 | 0 / 459 | 0 / 58 | 0 / 115 | 58 / 58 | `dependency_returning` 39.9, `dependency_back` 57.4 | 120 / 0 | 5/5 |
| [`auth-down-before_r1`](20261228-171946_auth-down-before_r1/summary.md) | `2.0.2-c0c29b8` | 58.9 | 8.35 | 0 / 471 | 0 / 59 | 0 / 118 | 59 / 59 (dos quais 55 `404`) | `dependency_returning` 39.9, `dependency_back` 58.9 | 121 / 0 | 4/4 |
| [`auth-down-before_r2`](20261228-181249_auth-down-before_r2/summary.md) | `2.0.2-c0c29b8` | 58.0 | 8.32 | 0 / 464 | 0 / 58 | 0 / 117 | 58 / 58 (dos quais 55 `404`) | `dependency_returning` 39.9, `dependency_back` 58.0 | 121 / 0 | 4/4 |
| [`auth-down-before-fallback_r1`](20261228-185657_auth-down-before-fallback_r1/summary.md) | `2.0.2-gate` | 61.5 | 8.38 | 0 / 493 | 0 / 62 | 0 / 123 | 62 / 62 (dos quais 60 `404`) | `dependency_returning` 39.9, `dependency_back` 61.5 | 124 / 0 | 4/4 |
| [`auth-down-before-fallback_r2`](20261228-190004_auth-down-before-fallback_r2/summary.md) | `2.0.2-gate` | 59.0 | 8.33 | 0 / 472 | 0 / 59 | 0 / 118 | 59 / 59 (dos quais 55 `404`) | `dependency_returning` 39.9, `dependency_back` 59.0 | 122 / 0 | 4/4 |
| [`broker-down_r1`](20261228-210523_broker-down_r1/summary.md) | `2.0.2-batch` | 57.0 | 0.0 | 0 / 456 | 0 / 57 | 0 / 114 | 0 / 57 | `saga_requested` 5.9, `dependency_returning` 40.2, `dependency_back` 57.0, `saga_finished` 57.6 | 121 / 0 | 6/6 |
| [`broker-down_r2`](20261228-203949_broker-down_r2/summary.md) | `2.0.2-batch` | 54.5 | 0.0 | 0 / 436 | 0 / 55 | 0 / 109 | 0 / 54 | `saga_requested` 5.6, `dependency_returning` 39.9, `dependency_back` 54.5, `saga_finished` 57.0 | 120 / 0 | 6/6 |
| [`broker-down-before-batch-confirms_r1`](20261228-193553_broker-down-before-batch-confirms_r1/summary.md) | `2.0.2-paged` | 54.4 | 0.0 | 0 / 435 | 0 / 55 | 0 / 109 | 0 / 54 | `saga_requested` 5.6, `dependency_returning` 39.9, `dependency_back` 54.4, `saga_finished` 57.7 | 121 / 0 | 6/6 |
| [`broker-down-before-batch-confirms_r2`](20261228-193859_broker-down-before-batch-confirms_r2/summary.md) | `2.0.2-paged` | 54.4 | 0.0 | 0 / 435 | 0 / 54 | 0 / 109 | 0 / 54 | `saga_requested` 5.6, `dependency_returning` 39.9, `dependency_back` 54.4, `saga_finished` 55.4 | 119 / 0 | 6/6 |
| [`broker-down-before-paging_r1`](20261228-185049_broker-down-before-paging_r1/summary.md) | `2.0.2-gate` | 54.3 | 0.0 | 0 / 434 | 0 / 54 | 0 / 108 | 0 / 54 | `saga_requested` 5.7, `dependency_returning` 39.9, `dependency_back` 54.3, `saga_finished` 55.9 | 119 / 0 | 6/6 |
| [`broker-down-before-paging_r2`](20261228-185352_broker-down-before-paging_r2/summary.md) | `2.0.2-gate` | 54.6 | 0.0 | 0 / 436 | 0 / 54 | 0 / 109 | 0 / 54 | `saga_requested` 5.5, `dependency_returning` 39.9, `dependency_back` 54.6, `saga_finished` 57.2 | 120 / 0 | 6/6 |
| [`gateway-kill_r1`](20261228-210053_gateway-kill_r1/summary.md) | `2.0.2-batch` | 18.5 | 41.79 | 56 / 134 | 7 / 17 | 14 / 33 | 7 / 17 | `redundancy_restored` 4.4 | 58 / 0 | 3/3 |
| [`gateway-kill_r2`](20261228-210305_gateway-kill_r2/summary.md) | `2.0.2-batch` | 18.8 | 41.87 | 57 / 136 | 7 / 17 | 14 / 33 | 7 / 17 | `redundancy_restored` 4.3 | 58 / 0 | 3/3 |
| [`health-rollback_r1`](20261228-205525_health-rollback_r1/summary.md) | `2.0.2-batch` | 104.8 | 0.0 | 0 / 839 | 0 / 105 | 0 / 210 | 0 / 105 | `fault_detected` 99.6, `recovered` 104.8 | 168 / 0 | 5/5 |
| [`health-rollback_r2`](20261228-200650_health-rollback_r2/summary.md) | `2.0.2-paged` | 111.4 | 0.0 | 0 / 891 | 0 / 112 | 0 / 223 | 0 / 111 | `fault_detected` 106.3, `recovered` 111.4 | 174 / 0 | 5/5 |
| [`health-rollback-before_r1`](20261228-182130_health-rollback-before_r1/summary.md) | `2.0.2-c0c29b8` | 115.0 | 0.0 | 0 / 920 | 0 / 115 | 0 / 230 | 0 / 115 | `fault_detected` 109.9, `recovered` 115.0 | 178 / 3 | 3/5 |
| [`health-rollback-before_r2`](20261228-182730_health-rollback-before_r2/summary.md) | `2.0.2-c0c29b8` | 220.8 | 0.0 | 0 / 1767 | 0 / 221 | 0 / 442 | 0 / 221 | `fault_detected` 215.7, `recovered` 220.8 | 284 / 7 | 3/5 |
| [`mongo-down_r1`](20261228-204254_mongo-down_r1/summary.md) | `2.0.2-batch` | 44.6 | 65.04 | 333 / 333 | 0 / 45 | 0 / 89 | 0 / 45 | `dependency_returning` 39.9, `dependency_back` 44.1, `read_model_rebuilt` 46.5, `outbox_drained` 46.8 | 109 / 0 | 7/7 |
| [`mongo-down_r2`](20261228-204548_mongo-down_r2/summary.md) | `2.0.2-batch` | 45.8 | 65.09 | 343 / 343 | 0 / 46 | 0 / 92 | 0 / 46 | `dependency_returning` 39.9, `dependency_back` 44.1, `read_model_rebuilt` 54.3, `outbox_drained` 54.6 | 117 / 0 | 7/7 |
| [`mongo-down-before_r1`](20261228-181551_mongo-down-before_r1/summary.md) | `2.0.2-c0c29b8` | 46.3 | 62.64 | 342 / 359 | 0 / 47 | 0 / 93 | 0 / 47 | `dependency_returning` 39.9, `dependency_back` 44.1 | 107 / 0 | 7/7 |
| [`mongo-down-before_r2`](20261228-181843_mongo-down-before_r2/summary.md) | `2.0.2-c0c29b8` | 46.1 | 62.32 | 339 / 358 | 0 / 47 | 0 / 93 | 0 / 46 | `dependency_returning` 39.9, `dependency_back` 44.1 | 107 / 0 | 7/7 |
| [`mongo-down-before-batch-confirms_r1`](20261228-194813_mongo-down-before-batch-confirms_r1/summary.md) | `2.0.2-paged` | 45.7 | 63.01 | 339 / 354 | 0 / 46 | 0 / 92 | 0 / 46 | `dependency_returning` 39.9, `dependency_back` 44.2 | 107 / 0 | 7/7 |
| [`mongo-down-before-batch-confirms_r2`](20261228-195127_mongo-down-before-batch-confirms_r2/summary.md) | `2.0.2-paged` | 44.8 | 63.38 | 334 / 347 | 0 / 45 | 0 / 90 | 0 / 45 | `dependency_returning` 39.9, `dependency_back` 44.1 | 107 / 0 | 7/7 |
| [`mongo-down-before-paging_r1`](20261228-190310_mongo-down-before-paging_r1/summary.md) | `2.0.2-gate` | 45.4 | 64.94 | 339 / 340 | 0 / 46 | 0 / 91 | 0 / 45 | `dependency_returning` 39.9, `dependency_back` 43.8 | 106 / 0 | 7/7 |
| [`mongo-down-before-paging_r2`](20261228-190654_mongo-down-before-paging_r2/summary.md) | `2.0.2-gate` | 45.7 | 65.02 | 342 / 342 | 0 / 46 | 0 / 92 | 0 / 46 | `dependency_returning` 39.9, `dependency_back` 44.2 | 107 / 0 | 7/7 |
| [`mongo-empty_r1`](20261228-204848_mongo-empty_r1/summary.md) | `2.0.2-batch` | 45.3 | 63.92 | 349 / 363 (dos quais 16 `404`) | 0 / 46 | 0 / 91 | 0 / 46 | `dependency_returning` 39.9, `dependency_back` 44.4, `read_model_rebuilt` 66.2, `outbox_drained` 66.5 | 129 / 0 | 6/7 |
| [`mongo-empty_r2`](20261228-205202_mongo-empty_r2/summary.md) | `2.0.2-batch` | 53.8 | 60.12 | 389 / 431 (dos quais 49 `404`) | 0 / 54 | 0 / 108 | 0 / 54 | `dependency_returning` 39.9, `dependency_back` 44.4, `read_model_rebuilt` 74.9, `outbox_drained` 75.1 | 138 / 0 | 5/7 |
| [`mongo-empty-before-batch-confirms_r1`](20261228-195438_mongo-empty-before-batch-confirms_r1/summary.md) | `2.0.2-paged` | 47.9 | 63.83 | 367 / 383 (dos quais 24 `404`) | 0 / 48 | 0 / 96 | 0 / 48 | `dependency_returning` 39.9, `dependency_back` 44.4 | 107 / 0 | 6/7 |
| [`mongo-empty-before-batch-confirms_r2`](20261228-195749_mongo-empty-before-batch-confirms_r2/summary.md) | `2.0.2-paged` | 45.9 | 64.81 | 350 / 356 (dos quais 10 `404`) | 0 / 46 | 0 / 92 | 0 / 46 | `dependency_returning` 39.9, `dependency_back` 44.1 | 107 / 0 | 5/6 |
| [`mongo-empty-before-paging_r1`](20261228-191839_mongo-empty-before-paging_r1/summary.md) | `2.0.2-gate` | 74.3 | 53.7 | 479 / 595 (dos quais 143 `404`) | 0 / 74 | 0 / 149 | 0 / 74 | `dependency_returning` 39.9, `dependency_back` 44.1 | 107 / 0 | 3/7 |
| [`mongo-empty-before-paging_r2`](20261228-192300_mongo-empty-before-paging_r2/summary.md) | `2.0.2-gate` | 74.3 | 54.03 | 483 / 595 (dos quais 145 `404`) | 0 / 75 | 0 / 149 | 0 / 75 | `dependency_returning` 39.9, `dependency_back` 44.1 | 107 / 0 | 3/7 |
| [`replica-kill-books-query_r1`](20261228-184125_replica-kill-books-query_r1/summary.md) | `2.0.2-gate` | 17.2 | 0.0 | 0 / 138 | 0 / 18 | 0 / 35 | 0 / 17 | `fault_detected` 0.4, `redundancy_restored` 17.2 | 80 / 0 | 6/6 |
| [`replica-kill-books-query_r2`](20261228-184350_replica-kill-books-query_r2/summary.md) | `2.0.2-gate` | 13.4 | 0.0 | 0 / 107 | 0 / 14 | 0 / 27 | 0 / 13 | `fault_detected` 1.7, `redundancy_restored` 13.4 | 76 / 0 | 6/6 |
| [`replica-kill-books-query-1replica-before_r1`](20261228-170948_replica-kill-books-query-1replica-before_r1/summary.md) | `2.0.2-c0c29b8` | 22.3 | 48.33 | 130 / 178 (dos quais 114 `404`) | 0 / 23 | 0 / 45 | 0 / 23 | `fault_detected` 2.0, `redundancy_restored` 22.3 | 85 / 0 | 5/6 |
| [`replica-kill-books-query-1replica-before_r2`](20261228-171216_replica-kill-books-query-1replica-before_r2/summary.md) | `2.0.2-c0c29b8` | 13.4 | 50.31 | 81 / 106 (dos quais 55 `404`) | 0 / 14 | 0 / 27 | 0 / 14 | `fault_detected` 3.5, `redundancy_restored` 13.4 | 76 / 0 | 5/6 |
| [`replica-kill-books-query-before_r1`](20261228-171506_replica-kill-books-query-before_r1/summary.md) | `2.0.2-c0c29b8` | 17.8 | 4.65 | 10 / 143 | 0 / 18 | 0 / 36 | 0 / 18 | `fault_detected` 2.7, `redundancy_restored` 17.8 | 80 / 0 | 5/6 |
| [`replica-kill-books-query-before_r2`](20261228-171727_replica-kill-books-query-before_r2/summary.md) | `2.0.2-c0c29b8` | 18.3 | 5.88 | 13 / 147 | 0 / 19 | 0 / 37 | 0 / 18 | `fault_detected` 3.5, `redundancy_restored` 18.3 | 81 / 0 | 5/6 |
| [`replica-kill-readers_r1`](20261228-184609_replica-kill-readers_r1/summary.md) | `2.0.2-gate` | 13.9 | 0.0 | 0 / 111 | 0 / 14 | 0 / 28 | 0 / 14 | `fault_detected` 2.2, `redundancy_restored` 13.9 | 77 / 0 | 6/6 |
| [`replica-kill-readers_r2`](20261228-184830_replica-kill-readers_r2/summary.md) | `2.0.2-gate` | 13.7 | 0.0 | 0 / 109 | 0 / 14 | 0 / 27 | 0 / 14 | `fault_detected` 2.2, `redundancy_restored` 13.7 | 76 / 0 | 6/6 |
| [`service-update_r1`](20261228-202034_service-update_r1/summary.md) | `2.0.2-paged` | 55.9 | 0.0 | 0 / 447 | 0 / 56 | 0 / 112 | 0 / 56 | `update_finished` 55.9 | 119 / 0 | 5/5 |
| [`service-update_r2`](20261228-202415_service-update_r2/summary.md) | `2.0.2-paged` | 54.7 | 0.0 | 0 / 438 | 0 / 55 | 0 / 110 | 0 / 55 | `update_finished` 54.7 | 118 / 0 | 5/5 |
| [`service-update-before_r1`](20261228-191502_service-update-before_r1/summary.md) | `2.0.2-c0c29b8` | 54.9 | 0.0 | 0 / 439 | 0 / 55 | 0 / 110 | 0 / 55 | `update_finished` 54.9 | 118 / 0 | 5/5 |
| [`service-update-before_r2`](20261228-183756_service-update-before_r2/summary.md) | `2.0.2-gate` | 49.7 | 0.0 | 0 / 397 | 0 / 50 | 0 / 100 | 0 / 50 | `update_finished` 49.7 | 112 / 0 | 5/5 |
| [`undetected-release_r1`](20261228-201133_undetected-release_r1/summary.md) | `2.0.2-paged` | 103.7 | 41.69 | 519 / 829 | 0 / 104 | 0 / 208 | 0 / 104 | `update_finished` 54.4, `operator_rollback` 74.4, `rollback_finished` 103.6 | 166 / 0 | 4/5 |
| [`undetected-release_r2`](20261228-201600_undetected-release_r2/summary.md) | `2.0.2-paged` | 108.2 | 39.85 | 518 / 866 | 0 / 109 | 0 / 217 | 0 / 108 | `update_finished` 59.4, `operator_rollback` 79.4, `rollback_finished` 108.2 | 171 / 0 | 4/5 |

## Recuperação depois de o MongoDB voltar

`—`: medida acrescentada depois dessa execução.

| Execução | Leituras sem erros (s) | Modelo de leitura completo (s) | Outbox escoada (s) | Livros | Eventos publicados na janela | Maior espera na Outbox (s) |
|---|---:|---:|---:|---:|---:|---:|
| [`mongo-down_r1`](20261228-204254_mongo-down_r1/summary.md) | 0.5 | 2.4 | 2.7 | 5810 | 11752 | 1.03 |
| [`mongo-down_r2`](20261228-204548_mongo-down_r2/summary.md) | 1.8 | 10.2 | 10.5 | 5950 | 12056 | 0.95 |
| [`mongo-down-before_r1`](20261228-181551_mongo-down-before_r1/summary.md) | — | — | — | 300 | 637 | 7.85 |
| [`mongo-down-before_r2`](20261228-181843_mongo-down-before_r2/summary.md) | — | — | — | 437 | 918 | 6.37 |
| [`mongo-down-before-batch-confirms_r1`](20261228-194813_mongo-down-before-batch-confirms_r1/summary.md) | — | — | — | 3928 | 7928 | 35.43 |
| [`mongo-down-before-batch-confirms_r2`](20261228-195127_mongo-down-before-batch-confirms_r2/summary.md) | — | — | — | 4066 | 8192 | 38.45 |
| [`mongo-down-before-paging_r1`](20261228-190310_mongo-down-before-paging_r1/summary.md) | — | — | — | 2281 | 4610 | 51.42 |
| [`mongo-down-before-paging_r2`](20261228-190654_mongo-down-before-paging_r2/summary.md) | — | — | — | 2419 | 76 | 0.5 |
| [`mongo-empty_r1`](20261228-204848_mongo-empty_r1/summary.md) | 1.0 | 21.9 | 22.2 | 6098 | 12354 | 1.05 |
| [`mongo-empty_r2`](20261228-205202_mongo-empty_r2/summary.md) | 9.4 | 30.6 | 30.8 | 6258 | 12699 | 0.99 |
| [`mongo-empty-before-batch-confirms_r1`](20261228-195438_mongo-empty-before-batch-confirms_r1/summary.md) | — | — | — | 4204 | 8466 | 40.17 |
| [`mongo-empty-before-batch-confirms_r2`](20261228-195749_mongo-empty-before-batch-confirms_r2/summary.md) | 1.9 | — | — | 4342 | 8741 | 40.67 |
| [`mongo-empty-before-paging_r1`](20261228-191839_mongo-empty-before-paging_r1/summary.md) | — | — | — | 2869 | 5476 | 76.87 |
| [`mongo-empty-before-paging_r2`](20261228-192300_mongo-empty-before-paging_r2/summary.md) | — | — | — | 3007 | 5026 | 78.48 |

## Um canal de notificação em baixo (`QA-AVAIL-03`)

| Execução | Empréstimos e devoluções falhados | SMS e *webhook* entregues nas falhas | p95 do atraso do *webhook*: normal · recusa · sem resposta (s) | Critérios |
|---|---:|---:|---:|---:|
| [`notification-failure_r1`](20261230-192607_notification-failure_r1/summary.md) | 0 / 460 | 420 / 420 | 0.5 · 0.51 · 48.69 | 4/5 |
| [`notification-failure_r2`](20261230-193110_notification-failure_r2/summary.md) | 0 / 460 | 420 / 420 | 0.51 · 0.5 · 48.69 | 4/5 |
| [`staging-notification-failure_r1`](20270101-130853_staging-notification-failure_r1/summary.md) | 0 / 462 | 422 / 422 | 0.36 · 0.5 · 39.84 | 4/5 |
| [`staging-notification-failure_r2`](20270101-131950_staging-notification-failure_r2/summary.md) | 0 / 460 | 420 / 420 | 0.5 · 0.34 · 39.53 | 4/5 |

## `lms-books` fornecido (*dual write*, sem Outbox) com o RabbitMQ em baixo

| Execução | Broker em baixo (s) | Escritas enviadas durante a queda | Confirmadas antes de o broker voltar | Confirmadas só depois | Falhadas | Falhadas mas gravadas | Confirmadas em falta na 2.ª instância | Escrita mais lenta (s) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| [`broker-down-dual-write_r1`](20261228-202740_broker-down-dual-write_r1/result.json) | 51.4 | 52 | 1 | 21 | 30 | 10 | 0 | 30.0 |
| [`broker-down-dual-write_r2`](20261228-203000_broker-down-dual-write_r2/result.json) | 51.4 | 52 | 1 | 20 | 31 | 10 | 0 | 30.0 |
