# 20261229-140311_rolling-update_r1

| | |
|---|---|
| from image | lms-lendings:v1 |
| to image | lms-lendings:v2 |
| expected | accepted |
| outcome | accepted |
| as expected | True |
| update seconds | 403 |
| new version ready after seconds | [66, 217] |
| first request on new version seconds | 66 |
| coexistence seconds | 156 |
| healthy replicas during update | {"min": 2, "max": 3} |
| requests | 4686 |
| failed | 2 |
| availability percent | 99.957 |
| requests by operation | {"average": 2344, "lend": 469, "return": 469, "search": 1404} |
| failures by operation | {"search": {"502": 1}, "average": {"504": 1}} |
| failures seconds from update | [221, 222] |
| answered by version | {"from": 1789, "to": 2897} |
| server errors by version | {"from": 2} |
| lendings confirmed | 469 |
| lendings in database | 469 |
| confirmed lendings lost | 0 |
