# Gradual Release Stage Analysis (`ISSUE-23` / `#52`)

- **Run directory:** `20270101-200105_staging_gradual-release_r2`
- **Max p95 gate:** `300.0 ms`
- **Overall verdict:** `PASS`

## Continuous Traffic by Stage (`ODSOFT 4.1`)

| # | Event | Stage | Requests | 2xx | 4xx | 5xx | Transport | Avail % | p50 (ms) | p95 (ms) | p99 (ms) | Gate |
|---:|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---|
| 1 | `stage_changed` | pct=0 | 310 | 310 | 0 | 0 | 0 | 100.00% | 7.15 | 15.75 | 22.14 | `PASS` |
| 2 | `stage_changed` | pct=10 | 310 | 310 | 0 | 0 | 0 | 100.00% | 6.62 | 12.00 | 15.68 | `PASS` |
| 3 | `stage_changed` | pct=25 | 310 | 310 | 0 | 0 | 0 | 100.00% | 6.96 | 12.21 | 19.89 | `PASS` |
| 4 | `stage_changed` | pct=50 | 310 | 310 | 0 | 0 | 0 | 100.00% | 6.37 | 12.28 | 19.29 | `PASS` |
| 5 | `stage_changed` | pct=100 | 361 | 361 | 0 | 0 | 0 | 100.00% | 6.67 | 10.74 | 14.67 | `PASS` |

## Audience Inclusion / Exclusion Verification (`ODSOFT 4.4`)

| Target % | Enabled | Included / Cohort | Adoption % | Expected | Mismatches | Replicas (`X-Served-By`) | Status |
|---:|---|---:|---:|---:|---:|---|---|
| 0% | `True` | 0/100 | 0.0% | 0 | 0 | `811bb9bc6c33:50, 9ce50277cca1:50` | `PASS` |
| 10% | `True` | 8/100 | 8.0% | 8 | 0 | `811bb9bc6c33:51, 9ce50277cca1:49` | `PASS` |
| 25% | `True` | 26/100 | 26.0% | 26 | 0 | `811bb9bc6c33:50, 9ce50277cca1:50` | `PASS` |
| 50% | `True` | 54/100 | 54.0% | 54 | 0 | `811bb9bc6c33:48, 9ce50277cca1:52` | `PASS` |
| 100% | `True` | 100/100 | 100.0% | 100 | 0 | `811bb9bc6c33:50, 9ce50277cca1:50` | `PASS` |
