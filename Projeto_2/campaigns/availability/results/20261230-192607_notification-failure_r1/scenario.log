# 20261230-192607_notification-failure_r1

| Phase | Lending requests (failed) | Lend p50 / p95 ms | Return p50 / p95 ms | Events | Email | SMS | Webhook | Webhook delay p50 / p95 / max s |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| warmup | 60 (0) | 13.5 / 24.5 | 7.3 / 11.5 | 60 | 60 | 60 | 60 | 0.26 / 0.5 / 0.53 |
| normal | 90 (0) | 11.9 / 18.4 | 6.8 / 9.9 | 90 | 88 | 90 | 90 | 0.31 / 0.5 / 0.54 |
| smtp_refuses | 90 (0) | 12.2 / 15.2 | 6.8 / 9.4 | 90 | 1 | 90 | 90 | 0.28 / 0.51 / 0.53 |
| normal_again | 60 (0) | 12.1 / 18.7 | 6.5 / 8.1 | 60 | 58 | 60 | 60 | 0.21 / 0.5 / 6.28 |
| smtp_hangs | 120 (0) | 12.4 / 19.9 | 6.6 / 9.5 | 120 | 102 | 120 | 120 | 26.57 / 48.69 / 51.61 |
| recovery | 40 (0) | 12.0 / 14.9 | 6.8 / 9.3 | 40 | 40 | 40 | 40 | 0.33 / 0.59 / 1.56 |

| Criterion | Met |
|---|---|
| no lending request fails | yes |
| p50 of the lending requests at most 1.10 times the normal one | yes |
| SMS and webhook deliver every event | yes |
| SMS and webhook p95 within 5 s | **no** |
| no event in the DLQ and no lending missing in lms-readers | yes |

SMTP connections by state of the server: {'ok': 357, 'refuse': 91, 'hang': 20}. DLQ of lms-readers: 0.
