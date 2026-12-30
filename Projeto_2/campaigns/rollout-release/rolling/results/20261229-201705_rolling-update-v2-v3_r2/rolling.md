# 20261229-201705_rolling-update-v2-v3_r2

| | |
|---|---|
| from image | lms-lendings:v2 |
| to image | lms-lendings:v3 |
| expected | accepted |
| outcome | accepted |
| as expected | True |
| update seconds | 503 |
| new version ready after seconds | [52, 259] |
| first request on new version seconds | 54 |
| coexistence seconds | 210 |
| healthy replicas during update | {"min": 2, "max": 3} |
| requests | 5674 |
| failed | 0 |
| availability percent | 100.0 |
| requests by operation | {"average": 2840, "lend": 565, "return": 565, "search": 1704} |
| failures by operation | {} |
| failures seconds from update | [] |
| answered by version | {"from": 1933, "to": 3741} |
| server errors by version | {} |
| lendings confirmed | 565 |
| lendings in database | 565 |
| confirmed lendings lost | 0 |
