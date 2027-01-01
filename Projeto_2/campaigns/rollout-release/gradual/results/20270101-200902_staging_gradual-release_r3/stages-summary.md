# Gradual Release Stage Analysis (`ISSUE-23` / `#52`)

- **Run directory:** `20270101-200902_staging_gradual-release_r3`
- **Max p95 gate:** `300.0 ms`
- **Overall verdict:** `PASS`

## Continuous Traffic by Stage (`ODSOFT 4.1`)

| # | Event | Stage | Requests | 2xx | 4xx | 5xx | Transport | Avail % | p50 (ms) | p95 (ms) | p99 (ms) | Gate |
|---:|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---|
| 1 | `stage_changed` | pct=0 | 310 | 310 | 0 | 0 | 0 | 100.00% | 6.17 | 10.44 | 16.71 | `PASS` |
| 2 | `stage_changed` | pct=10 | 311 | 311 | 0 | 0 | 0 | 100.00% | 6.43 | 12.31 | 17.78 | `PASS` |
| 3 | `stage_changed` | pct=25 | 320 | 320 | 0 | 0 | 0 | 100.00% | 6.16 | 11.43 | 16.72 | `PASS` |
| 4 | `stage_changed` | pct=50 | 319 | 319 | 0 | 0 | 0 | 100.00% | 6.18 | 11.12 | 14.69 | `PASS` |
| 5 | `stage_changed` | pct=100 | 349 | 349 | 0 | 0 | 0 | 100.00% | 5.95 | 10.12 | 15.27 | `PASS` |

## Audience Inclusion / Exclusion Verification (`ODSOFT 4.4`)

| Target % | Enabled | Included / Cohort | Adoption % | Expected | Mismatches | Replicas (`X-Served-By`) | Status |
|---:|---|---:|---:|---:|---:|---|---|
| 0% | `True` | 0/100 | 0.0% | 0 | 0 | `811bb9bc6c33:51, 9ce50277cca1:49` | `PASS` |
| 10% | `True` | 8/100 | 8.0% | 8 | 0 | `811bb9bc6c33:50, 9ce50277cca1:50` | `PASS` |
| 25% | `True` | 26/100 | 26.0% | 26 | 0 | `811bb9bc6c33:50, 9ce50277cca1:50` | `PASS` |
| 50% | `True` | 54/100 | 54.0% | 54 | 0 | `811bb9bc6c33:50, 9ce50277cca1:50` | `PASS` |
| 100% | `True` | 100/100 | 100.0% | 100 | 0 | `811bb9bc6c33:51, 9ce50277cca1:49` | `PASS` |
