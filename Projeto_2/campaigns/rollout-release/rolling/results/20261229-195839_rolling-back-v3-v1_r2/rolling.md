# 20261229-195839_rolling-back-v3-v1_r2

| | |
|---|---|
| from image | lms-lendings:v3 |
| to image | lms-lendings:v1 |
| expected | accepted |
| outcome | accepted |
| as expected | True |
| update seconds | 466 |
| new version ready after seconds | [47, 222] |
| first request on new version seconds | 51 |
| coexistence seconds | 175 |
| healthy replicas during update | {"min": 2, "max": 3} |
| requests | 5314 |
| failed | 0 |
| availability percent | 100.0 |
| requests by operation | {"average": 2657, "lend": 532, "return": 532, "search": 1593} |
| failures by operation | {} |
| failures seconds from update | [] |
| answered by version | {"from": 1727, "to": 3587} |
| server errors by version | {} |
| lendings confirmed | 532 |
| lendings in database | 532 |
| confirmed lendings lost | 0 |
