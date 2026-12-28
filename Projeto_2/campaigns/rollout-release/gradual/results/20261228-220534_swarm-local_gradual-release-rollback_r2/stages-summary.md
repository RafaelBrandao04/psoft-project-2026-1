# Gradual Release Stage Analysis (`ISSUE-23` / `#52`)

- **Run directory:** `20261228-220534_swarm-local_gradual-release-rollback_r2`
- **Max p95 gate:** `300.0 ms`
- **Overall verdict:** `PASS`

## Continuous Traffic by Stage (`ODSOFT 4.1`)

| # | Event | Stage | Requests | 2xx | 4xx | 5xx | Transport | Avail % | p50 (ms) | p95 (ms) | p99 (ms) | Gate |
|---:|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---|
| 1 | `stage_changed` | pct=0 | 310 | 310 | 0 | 0 | 0 | 100.00% | 8.90 | 14.59 | 23.45 | `PASS` |
| 2 | `stage_changed` | pct=10 | 310 | 310 | 0 | 0 | 0 | 100.00% | 8.58 | 13.72 | 15.81 | `PASS` |
| 3 | `stage_changed` | pct=25 | 300 | 300 | 0 | 0 | 0 | 100.00% | 8.89 | 13.39 | 17.30 | `PASS` |
| 4 | `rollback_triggered` | gate_breach_at_25 | 403 | 403 | 0 | 0 | 0 | 100.00% | 9.40 | 13.01 | 14.09 | `PASS` |

## Audience Inclusion / Exclusion Verification (`ODSOFT 4.4`)

| Target % | Enabled | Included / Cohort | Adoption % | Expected | Mismatches | Replicas (`X-Served-By`) | Status |
|---:|---|---:|---:|---:|---:|---|---|
| 0% | `True` | 0/100 | 0.0% | 0 | 0 | `authnusers-1:51, authnusers-2:49` | `PASS` |
| 10% | `True` | 8/100 | 8.0% | 8 | 0 | `authnusers-1:49, authnusers-2:51` | `PASS` |
| 25% | `True` | 26/100 | 26.0% | 26 | 0 | `authnusers-1:54, authnusers-2:46` | `PASS` |
| 0% | `False` | 0/100 | 0.0% | 0 | 0 | `authnusers-1:51, authnusers-2:49` | `PASS` |
