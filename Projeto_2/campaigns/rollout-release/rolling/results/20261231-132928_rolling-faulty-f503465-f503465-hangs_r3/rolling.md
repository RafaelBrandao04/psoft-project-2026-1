# 20261231-132928_rolling-faulty-f503465-f503465-hangs_r3

| | |
|---|---|
| from image | lms-lendings:f503465 |
| to image | lms-lendings:f503465-hangs |
| expected | rolled_back |
| outcome | rolled_back |
| as expected | True |
| update seconds | 138 |
| new version ready after seconds | [46] |
| first request on new version seconds | 47 |
| coexistence seconds | 24 |
| healthy replicas during update | {"min": 1, "max": 3} |
| requests | 2022 |
| failed | 27 |
| availability percent | 98.665 |
| requests by operation | {"average": 1016, "lend": 200, "return": 197, "search": 609} |
| failures by operation | {"return": {"no answer (1050)": 3}, "search": {"no answer (1050)": 10}, "lend": {"no answer (1050)": 3}, "average": {"no answer (1050)": 11}} |
| failures seconds from update | [74, 74, 74, 75, 75, 75, 75, 75, 76, 76, 76, 76, 77, 77, 77, 77, 78, 78, 78, 78, 78, 79, 79, 79, 80, 80, 80] |
| answered by version | {"from": 1914, "to": 108} |
| server errors by version | {} |
| lendings confirmed | 197 |
| lendings in database | 197 |
| confirmed lendings lost | 0 |
