# 20261229-194412_rolling-update-v2-v3_r1

| | |
|---|---|
| from image | lms-lendings:v2 |
| to image | lms-lendings:v3 |
| expected | accepted |
| outcome | accepted |
| as expected | True |
| update seconds | 481 |
| new version ready after seconds | [64, 234] |
| first request on new version seconds | 68 |
| coexistence seconds | 171 |
| healthy replicas during update | {"min": 2, "max": 3} |
| requests | 5457 |
| failed | 0 |
| availability percent | 100.0 |
| requests by operation | {"average": 2730, "lend": 546, "return": 546, "search": 1635} |
| failures by operation | {} |
| failures seconds from update | [] |
| answered by version | {"from": 1884, "to": 3573} |
| server errors by version | {} |
| lendings confirmed | 546 |
| lendings in database | 546 |
| confirmed lendings lost | 0 |
