# Gradual Release Stage Analysis (`ISSUE-23` / `#52`)

- **Run directory:** `20261228-215134_swarm-local_gradual-release_r1`
- **Max p95 gate:** `300.0 ms`
- **Overall verdict:** `PASS`

## Continuous Traffic by Stage (`ODSOFT 4.1`)

| # | Event | Stage | Requests | 2xx | 4xx | 5xx | Transport | Avail % | p50 (ms) | p95 (ms) | p99 (ms) | Gate |
|---:|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---|
| 1 | `stage_changed` | pct=0 | 310 | 310 | 0 | 0 | 0 | 100.00% | 12.14 | 25.28 | 39.85 | `PASS` |
| 2 | `stage_changed` | pct=10 | 320 | 320 | 0 | 0 | 0 | 100.00% | 11.10 | 24.81 | 32.82 | `PASS` |
| 3 | `stage_changed` | pct=25 | 310 | 310 | 0 | 0 | 0 | 100.00% | 11.21 | 25.77 | 34.88 | `PASS` |
| 4 | `stage_changed` | pct=50 | 310 | 310 | 0 | 0 | 0 | 100.00% | 10.04 | 21.32 | 31.87 | `PASS` |
| 5 | `stage_changed` | pct=100 | 401 | 401 | 0 | 0 | 0 | 100.00% | 9.95 | 22.08 | 32.55 | `PASS` |

## Audience Inclusion / Exclusion Verification (`ODSOFT 4.4`)

| Target % | Enabled | Included / Cohort | Adoption % | Expected | Mismatches | Replicas (`X-Served-By`) | Status |
|---:|---|---:|---:|---:|---:|---|---|
| 0% | `True` | 0/100 | 0.0% | 0 | 0 | `authnusers-1:51, authnusers-2:49` | `PASS` |
| 10% | `True` | 8/100 | 8.0% | 8 | 0 | `authnusers-1:48, authnusers-2:52` | `PASS` |
| 25% | `True` | 26/100 | 26.0% | 26 | 0 | `authnusers-1:48, authnusers-2:52` | `PASS` |
| 50% | `True` | 54/100 | 54.0% | 54 | 0 | `authnusers-1:48, authnusers-2:52` | `PASS` |
| 100% | `True` | 100/100 | 100.0% | 100 | 0 | `authnusers-1:49, authnusers-2:51` | `PASS` |
