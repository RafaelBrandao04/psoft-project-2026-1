# 20261229-192215_rolling-faulty-v3-v3-hangs_r1

| | |
|---|---|
| from image | lms-lendings:v3 |
| to image | lms-lendings:v3-hangs |
| expected | rolled_back |
| outcome | rolled_back |
| as expected | True |
| update seconds | 191 |
| new version ready after seconds | [51, 189] |
| first request on new version seconds | 56 |
| coexistence seconds | 18 |
| healthy replicas during update | {"min": 1, "max": 3} |
| requests | 2544 |
| failed | 27 |
| availability percent | 98.939 |
| requests by operation | {"average": 1275, "search": 762, "lend": 254, "return": 253} |
| failures by operation | {"average": {"no answer (1050)": 14}, "search": {"no answer (1050)": 9}, "lend": {"no answer (1050)": 1}, "return": {"no answer (1050)": 3}} |
| failures seconds from update | [76, 77, 77, 77, 77, 78, 78, 78, 78, 78, 79, 79, 79, 79, 79, 80, 80, 80, 80, 80, 81, 81, 81, 82, 82, 82, 83] |
| answered by version | {"from": 2464, "to": 80} |
| server errors by version | {} |
| lendings confirmed | 253 |
| lendings in database | 253 |
| confirmed lendings lost | 0 |
