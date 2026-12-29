# Gradual Release Stage Analysis (`ISSUE-23` / `#52`)

- **Run directory:** `20261229-003453_staging_gradual-release-rollback_r1`
- **Max p95 gate:** `300.0 ms`
- **Overall verdict:** `PASS`

## Continuous Traffic by Stage (`ODSOFT 4.1`)

| # | Event | Stage | Requests | 2xx | 4xx | 5xx | Transport | Avail % | p50 (ms) | p95 (ms) | p99 (ms) | Gate |
|---:|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---|
| 1 | `stage_changed` | pct=0 | 320 | 320 | 0 | 0 | 0 | 100.00% | 9.76 | 19.64 | 24.73 | `PASS` |
| 2 | `stage_changed` | pct=10 | 320 | 320 | 0 | 0 | 0 | 100.00% | 9.41 | 18.00 | 26.76 | `PASS` |
| 3 | `stage_changed` | pct=25 | 320 | 320 | 0 | 0 | 0 | 100.00% | 9.89 | 19.94 | 26.86 | `PASS` |
| 4 | `rollback_triggered` | gate_breach_at_25 | 345 | 345 | 0 | 0 | 0 | 100.00% | 9.95 | 18.27 | 31.06 | `PASS` |

## Audience Inclusion / Exclusion Verification (`ODSOFT 4.4`)

| Target % | Enabled | Included / Cohort | Adoption % | Expected | Mismatches | Replicas (`X-Served-By`) | Status |
|---:|---|---:|---:|---:|---:|---|---|
| 0% | `True` | 0/100 | 0.0% | 0 | 0 | `85aca112ec04:54, 9a3863de60ab:46` | `PASS` |
| 10% | `True` | 8/100 | 8.0% | 8 | 0 | `85aca112ec04:50, 9a3863de60ab:50` | `PASS` |
| 25% | `True` | 26/100 | 26.0% | 26 | 0 | `85aca112ec04:51, 9a3863de60ab:49` | `PASS` |
| 0% | `False` | 0/100 | 0.0% | 0 | 0 | `85aca112ec04:49, 9a3863de60ab:51` | `PASS` |
