# Campanha de disponibilidade: resumo gerado por `aggregate.py`

Falhas por operação: pedidos falhados / pedidos, da injeção até o sistema estar completo e sem erros.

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

## `lms-books` fornecido (*dual write*, sem Outbox) com o RabbitMQ em baixo

| Execução | Broker em baixo (s) | Escritas enviadas durante a queda | Confirmadas antes de o broker voltar | Confirmadas só depois | Falhadas | Falhadas mas gravadas | Confirmadas em falta na 2.ª instância | Escrita mais lenta (s) |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| [`broker-down-dual-write_r1`](20261228-202740_broker-down-dual-write_r1/result.json) | 51.4 | 52 | 1 | 21 | 30 | 10 | 0 | 30.0 |
| [`broker-down-dual-write_r2`](20261228-203000_broker-down-dual-write_r2/result.json) | 51.4 | 52 | 1 | 20 | 31 | 10 | 0 | 30.0 |
