# 20261229-195337_rolling-faulty-v3-v3-hangs_r2

| | |
|---|---|
| from image | lms-lendings:v3 |
| to image | lms-lendings:v3-hangs |
| expected | rolled_back |
| outcome | rolled_back |
| as expected | True |
| update seconds | 217 |
| new version ready after seconds | [49, 206] |
| first request on new version seconds | 54 |
| coexistence seconds | 160 |
| healthy replicas during update | {"min": 1, "max": 3} |
| requests | 2810 |
| failed | 24 |
| availability percent | 99.146 |
| requests by operation | {"average": 1408, "lend": 280, "return": 279, "search": 843} |
| failures by operation | {"average": {"no answer (1050)": 13}, "return": {"no answer (1050)": 3}, "search": {"no answer (1050)": 7}, "lend": {"no answer (1050)": 1}} |
| failures seconds from update | [79, 79, 79, 79, 80, 80, 80, 80, 80, 81, 81, 81, 81, 81, 82, 82, 82, 83, 83, 83, 83, 83, 84, 84] |
| answered by version | {"from": 2685, "to": 125} |
| server errors by version | {} |
| lendings confirmed | 279 |
| lendings in database | 279 |
| confirmed lendings lost | 0 |
