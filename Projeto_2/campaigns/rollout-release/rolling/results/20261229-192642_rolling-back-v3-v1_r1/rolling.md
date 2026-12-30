# 20261229-192642_rolling-back-v3-v1_r1

| | |
|---|---|
| from image | lms-lendings:v3 |
| to image | lms-lendings:v1 |
| expected | accepted |
| outcome | accepted |
| as expected | True |
| update seconds | 444 |
| new version ready after seconds | [39, 202] |
| first request on new version seconds | 42 |
| coexistence seconds | 162 |
| healthy replicas during update | {"min": 2, "max": 3} |
| requests | 5095 |
| failed | 0 |
| availability percent | 100.0 |
| requests by operation | {"average": 2548, "lend": 510, "return": 510, "search": 1527} |
| failures by operation | {} |
| failures seconds from update | [] |
| answered by version | {"from": 1575, "to": 3520} |
| server errors by version | {} |
| lendings confirmed | 510 |
| lendings in database | 510 |
| confirmed lendings lost | 0 |
