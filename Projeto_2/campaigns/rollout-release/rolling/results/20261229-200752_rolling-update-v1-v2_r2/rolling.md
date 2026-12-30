# 20261229-200752_rolling-update-v1-v2_r2

| | |
|---|---|
| from image | lms-lendings:v1 |
| to image | lms-lendings:v2 |
| expected | accepted |
| outcome | accepted |
| as expected | True |
| update seconds | 465 |
| new version ready after seconds | [53, 218] |
| first request on new version seconds | 57 |
| coexistence seconds | 165 |
| healthy replicas during update | {"min": 2, "max": 3} |
| requests | 5296 |
| failed | 0 |
| availability percent | 100.0 |
| requests by operation | {"average": 2650, "lend": 528, "return": 528, "search": 1590} |
| failures by operation | {} |
| failures seconds from update | [] |
| answered by version | {"from": 1738, "to": 3558} |
| server errors by version | {} |
| lendings confirmed | 528 |
| lendings in database | 528 |
| confirmed lendings lost | 0 |
