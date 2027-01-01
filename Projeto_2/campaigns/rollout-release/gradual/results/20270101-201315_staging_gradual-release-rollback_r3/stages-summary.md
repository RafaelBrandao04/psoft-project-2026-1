# Gradual Release Stage Analysis (`ISSUE-23` / `#52`)

- **Run directory:** `20270101-201315_staging_gradual-release-rollback_r3`
- **Max p95 gate:** `300.0 ms`
- **Overall verdict:** `PASS`

## Continuous Traffic by Stage (`ODSOFT 4.1`)

| # | Event | Stage | Requests | 2xx | 4xx | 5xx | Transport | Avail % | p50 (ms) | p95 (ms) | p99 (ms) | Gate |
|---:|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---|
| 1 | `stage_changed` | pct=0 | 310 | 310 | 0 | 0 | 0 | 100.00% | 5.86 | 12.29 | 17.33 | `PASS` |
| 2 | `stage_changed` | pct=10 | 310 | 310 | 0 | 0 | 0 | 100.00% | 6.23 | 10.53 | 16.68 | `PASS` |
| 3 | `stage_changed` | pct=25 | 310 | 310 | 0 | 0 | 0 | 100.00% | 6.12 | 9.88 | 12.82 | `PASS` |
| 4 | `rollback_triggered` | gate_breach_at_25 | 371 | 371 | 0 | 0 | 0 | 100.00% | 5.56 | 9.04 | 12.15 | `PASS` |

## Audience Inclusion / Exclusion Verification (`ODSOFT 4.4`)

| Target % | Enabled | Included / Cohort | Adoption % | Expected | Mismatches | Replicas (`X-Served-By`) | Status |
|---:|---|---:|---:|---:|---:|---|---|
| 0% | `True` | 0/100 | 0.0% | 0 | 0 | `811bb9bc6c33:49, 9ce50277cca1:51` | `PASS` |
| 10% | `True` | 8/100 | 8.0% | 8 | 0 | `811bb9bc6c33:48, 9ce50277cca1:52` | `PASS` |
| 25% | `True` | 26/100 | 26.0% | 26 | 0 | `811bb9bc6c33:50, 9ce50277cca1:50` | `PASS` |
| 0% | `False` | 0/100 | 0.0% | 0 | 0 | `811bb9bc6c33:49, 9ce50277cca1:51` | `PASS` |
