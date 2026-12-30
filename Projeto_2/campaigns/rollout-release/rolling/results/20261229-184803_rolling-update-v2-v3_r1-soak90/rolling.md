# 20261229-184803_rolling-update-v2-v3_r1

| | |
|---|---|
| from image | lms-lendings:v2 |
| to image | lms-lendings:v3 |
| expected | accepted |
| outcome | accepted |
| as expected | True |
| update seconds | 361 |
| new version ready after seconds | [40, 179] |
| first request on new version seconds | 44 |
| coexistence seconds | 140 |
| healthy replicas during update | {"min": 2, "max": 3} |
| requests | 4262 |
| failed | 0 |
| availability percent | 100.0 |
| requests by operation | {"average": 2132, "lend": 426, "return": 426, "search": 1278} |
| failures by operation | {} |
| failures seconds from update | [] |
| answered by version | {"from": 1480, "to": 2782} |
| server errors by version | {} |
| lendings confirmed | 426 |
| lendings in database | 426 |
| confirmed lendings lost | 0 |
