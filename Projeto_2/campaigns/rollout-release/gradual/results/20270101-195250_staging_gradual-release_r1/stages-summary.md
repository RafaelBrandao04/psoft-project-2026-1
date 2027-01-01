# Gradual Release Stage Analysis (`ISSUE-23` / `#52`)

- **Run directory:** `20270101-195250_staging_gradual-release_r1`
- **Max p95 gate:** `300.0 ms`
- **Overall verdict:** `PASS`

## Continuous Traffic by Stage (`ODSOFT 4.1`)

| # | Event | Stage | Requests | 2xx | 4xx | 5xx | Transport | Avail % | p50 (ms) | p95 (ms) | p99 (ms) | Gate |
|---:|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---|
| 1 | `stage_changed` | pct=0 | 310 | 310 | 0 | 0 | 0 | 100.00% | 10.44 | 22.23 | 32.15 | `PASS` |
| 2 | `stage_changed` | pct=10 | 310 | 310 | 0 | 0 | 0 | 100.00% | 9.44 | 23.33 | 30.29 | `PASS` |
| 3 | `stage_changed` | pct=25 | 310 | 310 | 0 | 0 | 0 | 100.00% | 9.15 | 25.75 | 49.16 | `PASS` |
| 4 | `stage_changed` | pct=50 | 310 | 310 | 0 | 0 | 0 | 100.00% | 9.00 | 29.95 | 95.44 | `PASS` |
| 5 | `stage_changed` | pct=100 | 366 | 366 | 0 | 0 | 0 | 100.00% | 8.12 | 19.57 | 29.35 | `PASS` |

## Audience Inclusion / Exclusion Verification (`ODSOFT 4.4`)

| Target % | Enabled | Included / Cohort | Adoption % | Expected | Mismatches | Replicas (`X-Served-By`) | Status |
|---:|---|---:|---:|---:|---:|---|---|
| 0% | `True` | 0/100 | 0.0% | 0 | 0 | `811bb9bc6c33:54, 9ce50277cca1:46` | `PASS` |
| 10% | `True` | 8/100 | 8.0% | 8 | 0 | `811bb9bc6c33:48, 9ce50277cca1:52` | `PASS` |
| 25% | `True` | 26/100 | 26.0% | 26 | 0 | `811bb9bc6c33:52, 9ce50277cca1:48` | `PASS` |
| 50% | `True` | 54/100 | 54.0% | 54 | 0 | `811bb9bc6c33:50, 9ce50277cca1:50` | `PASS` |
| 100% | `True` | 100/100 | 100.0% | 100 | 0 | `811bb9bc6c33:50, 9ce50277cca1:50` | `PASS` |
