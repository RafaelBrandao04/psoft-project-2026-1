# Gradual Release Stage Analysis (`ISSUE-23` / `#52`)

- **Run directory:** `20261229-003033_staging_gradual-release_r1`
- **Max p95 gate:** `300.0 ms`
- **Overall verdict:** `PASS`

## Continuous Traffic by Stage (`ODSOFT 4.1`)

| # | Event | Stage | Requests | 2xx | 4xx | 5xx | Transport | Avail % | p50 (ms) | p95 (ms) | p99 (ms) | Gate |
|---:|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---|
| 1 | `stage_changed` | pct=0 | 320 | 320 | 0 | 0 | 0 | 100.00% | 15.84 | 61.41 | 87.64 | `PASS` |
| 2 | `stage_changed` | pct=10 | 310 | 310 | 0 | 0 | 0 | 100.00% | 11.96 | 23.41 | 32.19 | `PASS` |
| 3 | `stage_changed` | pct=25 | 310 | 310 | 0 | 0 | 0 | 100.00% | 10.86 | 18.99 | 29.11 | `PASS` |
| 4 | `stage_changed` | pct=50 | 310 | 310 | 0 | 0 | 0 | 100.00% | 10.64 | 19.31 | 31.18 | `PASS` |
| 5 | `stage_changed` | pct=100 | 359 | 359 | 0 | 0 | 0 | 100.00% | 9.97 | 16.50 | 25.64 | `PASS` |

## Audience Inclusion / Exclusion Verification (`ODSOFT 4.4`)

| Target % | Enabled | Included / Cohort | Adoption % | Expected | Mismatches | Replicas (`X-Served-By`) | Status |
|---:|---|---:|---:|---:|---:|---|---|
| 0% | `True` | 0/100 | 0.0% | 0 | 0 | `85aca112ec04:44, 9a3863de60ab:56` | `PASS` |
| 10% | `True` | 8/100 | 8.0% | 8 | 0 | `85aca112ec04:56, 9a3863de60ab:44` | `PASS` |
| 25% | `True` | 26/100 | 26.0% | 26 | 0 | `85aca112ec04:46, 9a3863de60ab:54` | `PASS` |
| 50% | `True` | 54/100 | 54.0% | 54 | 0 | `85aca112ec04:49, 9a3863de60ab:51` | `PASS` |
| 100% | `True` | 100/100 | 100.0% | 100 | 0 | `85aca112ec04:47, 9a3863de60ab:53` | `PASS` |
