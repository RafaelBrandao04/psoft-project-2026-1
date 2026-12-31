# 20261231-124436_rolling-faulty-f503465-f503465-hangs_r1

| | |
|---|---|
| from image | lms-lendings:f503465 |
| to image | lms-lendings:f503465-hangs |
| expected | rolled_back |
| outcome | rolled_back |
| as expected | True |
| update seconds | 211 |
| new version ready after seconds | [46, 201] |
| first request on new version seconds | 50 |
| coexistence seconds | 161 |
| healthy replicas during update | {"min": 1, "max": 3} |
| requests | 2752 |
| failed | 24 |
| availability percent | 99.128 |
| requests by operation | {"average": 1380, "lend": 274, "return": 272, "search": 826} |
| failures by operation | {"search": {"no answer (1050)": 8}, "return": {"no answer (1050)": 3}, "average": {"no answer (1050)": 11}, "lend": {"no answer (1050)": 2}} |
| failures seconds from update | [75, 75, 75, 75, 76, 76, 76, 76, 76, 77, 77, 77, 77, 78, 78, 78, 78, 79, 79, 79, 79, 80, 80, 81] |
| answered by version | {"from": 2631, "to": 121} |
| server errors by version | {} |
| lendings confirmed | 272 |
| lendings in database | 272 |
| confirmed lendings lost | 0 |
