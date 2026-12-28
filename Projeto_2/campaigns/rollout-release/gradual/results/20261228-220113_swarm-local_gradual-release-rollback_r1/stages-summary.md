# Gradual Release Stage Analysis (`ISSUE-23` / `#52`)

- **Run directory:** `20261228-220113_swarm-local_gradual-release-rollback_r1`
- **Max p95 gate:** `300.0 ms`
- **Overall verdict:** `PASS`

## Continuous Traffic by Stage (`ODSOFT 4.1`)

| # | Event | Stage | Requests | 2xx | 4xx | 5xx | Transport | Avail % | p50 (ms) | p95 (ms) | p99 (ms) | Gate |
|---:|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---|
| 1 | `stage_changed` | pct=0 | 310 | 310 | 0 | 0 | 0 | 100.00% | 10.21 | 21.90 | 34.81 | `PASS` |
| 2 | `stage_changed` | pct=10 | 310 | 310 | 0 | 0 | 0 | 100.00% | 9.00 | 20.04 | 29.58 | `PASS` |
| 3 | `stage_changed` | pct=25 | 310 | 310 | 0 | 0 | 0 | 100.00% | 8.88 | 14.04 | 24.53 | `PASS` |
| 4 | `rollback_triggered` | gate_breach_at_25 | 413 | 413 | 0 | 0 | 0 | 100.00% | 9.15 | 14.12 | 24.97 | `PASS` |

## Audience Inclusion / Exclusion Verification (`ODSOFT 4.4`)

| Target % | Enabled | Included / Cohort | Adoption % | Expected | Mismatches | Replicas (`X-Served-By`) | Status |
|---:|---|---:|---:|---:|---:|---|---|
| 0% | `True` | 0/100 | 0.0% | 0 | 0 | `authnusers-1:47, authnusers-2:53` | `PASS` |
| 10% | `True` | 8/100 | 8.0% | 8 | 0 | `authnusers-1:53, authnusers-2:47` | `PASS` |
| 25% | `True` | 26/100 | 26.0% | 26 | 0 | `authnusers-1:53, authnusers-2:47` | `PASS` |
| 0% | `False` | 0/100 | 0.0% | 0 | 0 | `authnusers-1:49, authnusers-2:51` | `PASS` |
