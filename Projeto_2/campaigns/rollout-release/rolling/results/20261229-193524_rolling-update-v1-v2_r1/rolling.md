# 20261229-193524_rolling-update-v1-v2_r1

| | |
|---|---|
| from image | lms-lendings:v1 |
| to image | lms-lendings:v2 |
| expected | accepted |
| outcome | accepted |
| as expected | True |
| update seconds | 449 |
| new version ready after seconds | [44, 204] |
| first request on new version seconds | 45 |
| coexistence seconds | 162 |
| healthy replicas during update | {"min": 2, "max": 3} |
| requests | 5145 |
| failed | 0 |
| availability percent | 100.0 |
| requests by operation | {"average": 2573, "lend": 515, "return": 515, "search": 1542} |
| failures by operation | {} |
| failures seconds from update | [] |
| answered by version | {"from": 1607, "to": 3538} |
| server errors by version | {} |
| lendings confirmed | 515 |
| lendings in database | 515 |
| confirmed lendings lost | 0 |
