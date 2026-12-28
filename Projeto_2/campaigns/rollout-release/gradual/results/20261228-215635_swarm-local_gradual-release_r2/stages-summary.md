# Gradual Release Stage Analysis (`ISSUE-23` / `#52`)

- **Run directory:** `20261228-215635_swarm-local_gradual-release_r2`
- **Max p95 gate:** `300.0 ms`
- **Overall verdict:** `PASS`

## Continuous Traffic by Stage (`ODSOFT 4.1`)

| # | Event | Stage | Requests | 2xx | 4xx | 5xx | Transport | Avail % | p50 (ms) | p95 (ms) | p99 (ms) | Gate |
|---:|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---|
| 1 | `stage_changed` | pct=0 | 320 | 320 | 0 | 0 | 0 | 100.00% | 10.24 | 20.76 | 32.41 | `PASS` |
| 2 | `stage_changed` | pct=10 | 320 | 320 | 0 | 0 | 0 | 100.00% | 10.18 | 20.00 | 26.85 | `PASS` |
| 3 | `stage_changed` | pct=25 | 320 | 320 | 0 | 0 | 0 | 100.00% | 9.60 | 21.66 | 32.36 | `PASS` |
| 4 | `stage_changed` | pct=50 | 320 | 320 | 0 | 0 | 0 | 100.00% | 10.14 | 21.23 | 29.99 | `PASS` |
| 5 | `stage_changed` | pct=100 | 362 | 362 | 0 | 0 | 0 | 100.00% | 9.66 | 19.59 | 28.84 | `PASS` |

## Audience Inclusion / Exclusion Verification (`ODSOFT 4.4`)

| Target % | Enabled | Included / Cohort | Adoption % | Expected | Mismatches | Replicas (`X-Served-By`) | Status |
|---:|---|---:|---:|---:|---:|---|---|
| 0% | `True` | 0/100 | 0.0% | 0 | 0 | `authnusers-1:53, authnusers-2:47` | `PASS` |
| 10% | `True` | 8/100 | 8.0% | 8 | 0 | `authnusers-1:49, authnusers-2:51` | `PASS` |
| 25% | `True` | 26/100 | 26.0% | 26 | 0 | `authnusers-1:47, authnusers-2:53` | `PASS` |
| 50% | `True` | 54/100 | 54.0% | 54 | 0 | `authnusers-1:49, authnusers-2:51` | `PASS` |
| 100% | `True` | 100/100 | 100.0% | 100 | 0 | `authnusers-1:48, authnusers-2:52` | `PASS` |
