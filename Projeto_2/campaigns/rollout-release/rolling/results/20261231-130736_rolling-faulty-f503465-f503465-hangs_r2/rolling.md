# 20261231-130736_rolling-faulty-f503465-f503465-hangs_r2

| | |
|---|---|
| from image | lms-lendings:f503465 |
| to image | lms-lendings:f503465-hangs |
| expected | rolled_back |
| outcome | rolled_back |
| as expected | True |
| update seconds | 134 |
| new version ready after seconds | [45] |
| first request on new version seconds | 50 |
| coexistence seconds | 21 |
| healthy replicas during update | {"min": 1, "max": 3} |
| requests | 1983 |
| failed | 25 |
| availability percent | 98.739 |
| requests by operation | {"average": 994, "lend": 198, "return": 197, "search": 594} |
| failures by operation | {"average": {"no answer (1050)": 12}, "return": {"no answer (1050)": 3}, "search": {"no answer (1050)": 9}, "lend": {"no answer (1050)": 1}} |
| failures seconds from update | [75, 75, 75, 75, 76, 76, 76, 76, 76, 77, 77, 77, 77, 77, 78, 78, 78, 78, 78, 79, 79, 79, 79, 80, 80] |
| answered by version | {"from": 1883, "to": 100} |
| server errors by version | {} |
| lendings confirmed | 197 |
| lendings in database | 197 |
| confirmed lendings lost | 0 |
