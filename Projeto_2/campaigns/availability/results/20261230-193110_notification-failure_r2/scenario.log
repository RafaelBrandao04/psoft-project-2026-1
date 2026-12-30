# 20261230-193110_notification-failure_r2

| Phase | Lending requests (failed) | Lend p50 / p95 ms | Return p50 / p95 ms | Events | Email | SMS | Webhook | Webhook delay p50 / p95 / max s |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| warmup | 60 (0) | 12.6 / 20.6 | 6.8 / 12.3 | 60 | 60 | 60 | 60 | 0.25 / 0.5 / 0.54 |
| normal | 90 (0) | 12.3 / 19.0 | 6.7 / 9.4 | 90 | 88 | 90 | 90 | 0.3 / 0.51 / 0.53 |
| smtp_refuses | 90 (0) | 12.6 / 17.2 | 6.6 / 9.9 | 90 | 2 | 90 | 90 | 0.29 / 0.5 / 0.53 |
| normal_again | 60 (0) | 13.0 / 15.7 | 7.1 / 8.5 | 60 | 58 | 60 | 60 | 0.25 / 0.53 / 6.28 |
| smtp_hangs | 120 (0) | 12.8 / 17.1 | 6.7 / 9.6 | 120 | 102 | 120 | 120 | 26.6 / 48.69 / 51.61 |
| recovery | 40 (0) | 12.5 / 16.4 | 6.5 / 8.6 | 40 | 40 | 40 | 40 | 0.22 / 0.65 / 1.61 |

| Criterion | Met |
|---|---|
| no lending request fails | yes |
| p50 of the lending requests at most 1.10 times the normal one | yes |
| SMS and webhook deliver every event | yes |
| SMS and webhook p95 within 5 s | **no** |
| no event in the DLQ and no lending missing in lms-readers | yes |

SMTP connections by state of the server: {'ok': 352, 'refuse': 90, 'hang': 20}. DLQ of lms-readers: 0.
