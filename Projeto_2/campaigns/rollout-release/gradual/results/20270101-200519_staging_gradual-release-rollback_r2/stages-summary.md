# Gradual Release Stage Analysis (`ISSUE-23` / `#52`)

- **Run directory:** `20270101-200519_staging_gradual-release-rollback_r2`
- **Max p95 gate:** `300.0 ms`
- **Overall verdict:** `PASS`

## Continuous Traffic by Stage (`ODSOFT 4.1`)

| # | Event | Stage | Requests | 2xx | 4xx | 5xx | Transport | Avail % | p50 (ms) | p95 (ms) | p99 (ms) | Gate |
|---:|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---|
| 1 | `stage_changed` | pct=0 | 310 | 310 | 0 | 0 | 0 | 100.00% | 6.73 | 11.43 | 16.44 | `PASS` |
| 2 | `stage_changed` | pct=10 | 310 | 310 | 0 | 0 | 0 | 100.00% | 6.54 | 12.15 | 19.85 | `PASS` |
| 3 | `stage_changed` | pct=25 | 310 | 310 | 0 | 0 | 0 | 100.00% | 6.58 | 13.47 | 26.33 | `PASS` |
| 4 | `rollback_triggered` | gate_breach_at_25 | 372 | 372 | 0 | 0 | 0 | 100.00% | 6.30 | 11.27 | 14.99 | `PASS` |

## Audience Inclusion / Exclusion Verification (`ODSOFT 4.4`)

| Target % | Enabled | Included / Cohort | Adoption % | Expected | Mismatches | Replicas (`X-Served-By`) | Status |
|---:|---|---:|---:|---:|---:|---|---|
| 0% | `True` | 0/100 | 0.0% | 0 | 0 | `811bb9bc6c33:52, 9ce50277cca1:48` | `PASS` |
| 10% | `True` | 8/100 | 8.0% | 8 | 0 | `811bb9bc6c33:51, 9ce50277cca1:49` | `PASS` |
| 25% | `True` | 26/100 | 26.0% | 26 | 0 | `811bb9bc6c33:50, 9ce50277cca1:50` | `PASS` |
| 0% | `False` | 0/100 | 0.0% | 0 | 0 | `811bb9bc6c33:50, 9ce50277cca1:50` | `PASS` |
