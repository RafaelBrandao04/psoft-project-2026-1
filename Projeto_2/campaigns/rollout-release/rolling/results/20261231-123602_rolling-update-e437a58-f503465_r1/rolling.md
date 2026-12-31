# 20261231-123602_rolling-update-e437a58-f503465_r1

| | |
|---|---|
| from image | lms-lendings:e437a58 |
| to image | lms-lendings:f503465 |
| expected | accepted |
| outcome | accepted |
| as expected | True |
| update seconds | 431 |
| new version ready after seconds | [34, 187] |
| first request on new version seconds | 36 |
| coexistence seconds | 156 |
| healthy replicas during update | {"min": 2, "max": 3} |
| requests | 4959 |
| failed | 2 |
| availability percent | 99.96 |
| requests by operation | {"average": 2480, "search": 1488, "lend": 496, "return": 495} |
| failures by operation | {"search": {"504": 1}, "lend": {"504": 1}} |
| failures seconds from update | [191, 191] |
| answered by version | {"from": 1475, "to": 3484} |
| server errors by version | {"from": 2} |
| lendings confirmed | 495 |
| lendings in database | 495 |
| confirmed lendings lost | 0 |
