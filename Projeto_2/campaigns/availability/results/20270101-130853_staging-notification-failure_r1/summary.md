# 20270101-130853_staging-notification-failure_r1

| Phase | Lending requests (failed) | Lend p50 / p95 ms | Return p50 / p95 ms | Events | Email | SMS | Webhook | Webhook delay p50 / p95 / max s |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| warmup | 60 (0) | 27.6 / 37.7 | 6.0 / 11.8 | 60 | 60 | 60 | 60 | 0.4 / 0.54 / 1.83 |
| normal | 90 (0) | 26.5 / 33.6 | 5.6 / 8.1 | 90 | 90 | 90 | 90 | 0.2 / 0.36 / 0.52 |
| smtp_refuses | 90 (0) | 24.8 / 32.6 | 4.9 / 7.5 | 90 | 0 | 90 | 90 | 0.2 / 0.5 / 0.53 |
| normal_again | 60 (0) | 24.5 / 28.7 | 4.9 / 7.2 | 60 | 60 | 60 | 60 | 0.34 / 0.43 / 0.45 |
| smtp_hangs | 120 (0) | 24.6 / 32.1 | 5.0 / 6.6 | 121 | 82 | 121 | 121 | 22.23 / 39.84 / 42.8 |
| recovery | 42 (0) | 25.2 / 29.6 | 5.0 / 6.9 | 41 | 41 | 41 | 41 | 0.45 / 0.68 / 1.84 |

| Criterion | Met |
|---|---|
| no lending request fails | yes |
| p50 of the lending requests at most 1.10 times the normal one | yes |
| SMS and webhook deliver every event | yes |
| SMS and webhook p95 within 5 s | **no** |
| no event in the DLQ and no lending missing in lms-readers | yes |

SMTP connections by state of the server: {'ok': 333, 'refuse': 90, 'hang': 39}. DLQ of lms-readers: 0.
