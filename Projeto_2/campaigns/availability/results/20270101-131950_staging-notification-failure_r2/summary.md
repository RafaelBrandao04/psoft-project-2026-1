# 20270101-131950_staging-notification-failure_r2

| Phase | Lending requests (failed) | Lend p50 / p95 ms | Return p50 / p95 ms | Events | Email | SMS | Webhook | Webhook delay p50 / p95 / max s |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| warmup | 60 (0) | 25.2 / 33.8 | 5.1 / 9.8 | 60 | 60 | 60 | 60 | 0.13 / 0.52 / 1.05 |
| normal | 90 (0) | 25.3 / 31.0 | 5.2 / 7.4 | 90 | 88 | 90 | 90 | 0.34 / 0.5 / 0.52 |
| smtp_refuses | 90 (0) | 25.0 / 30.6 | 5.0 / 6.2 | 90 | 2 | 90 | 90 | 0.18 / 0.34 / 0.51 |
| normal_again | 60 (0) | 24.6 / 29.3 | 5.0 / 6.5 | 60 | 58 | 60 | 60 | 0.41 / 0.53 / 6.08 |
| smtp_hangs | 120 (0) | 24.9 / 31.5 | 5.1 / 7.8 | 120 | 83 | 120 | 120 | 21.9 / 39.53 / 42.48 |
| recovery | 40 (0) | 26.3 / 30.3 | 4.9 / 6.5 | 40 | 40 | 40 | 40 | 0.09 / 0.51 / 0.55 |

| Criterion | Met |
|---|---|
| no lending request fails | yes |
| p50 of the lending requests at most 1.10 times the normal one | yes |
| SMS and webhook deliver every event | yes |
| SMS and webhook p95 within 5 s | **no** |
| no event in the DLQ and no lending missing in lms-readers | yes |

SMTP connections by state of the server: {'ok': 333, 'refuse': 90, 'hang': 39}. DLQ of lms-readers: 0.
