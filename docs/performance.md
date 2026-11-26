| Item | Details |
| --- | --- |
| Run | Start the API with `./mvnw spring-boot:run`, then `k6 run scripts/load-test.js`. |
| Settings | Defaults: localhost:8080, 20 users, 60s load, 100ms pause per user between visits to all four APIs; about 3 minutes including verification. Override: `k6 run -e BASE_URL=http://localhost:8080 -e VUS=20 -e DURATION=60s scripts/load-test.js`. |
| Rate-limit checks | 10 requests per 60s per source IP. Cool down 61s; burst 20 per API: ten `200`s, ten `429`s. Validate remaining capacity, `Retry-After` (1–60s), error JSON, and recovery after 61s. Avoid fixed-window boundaries. |
| Pass criteria | All checks pass; no unexpected HTTP/network failures; both statuses observed per API under load; p95 <500ms separately for `200` and `429`. Failures exit nonzero and invalid `429` responses log their API and headers. |
| Local full run (2026-11-27) | **PASS:** all 203,309 checks passed after moving the sliding-window clock read inside its lock; a regression test reproduces the old `Retry-After: 61` race. 40,640 load requests in 60s (~677/s); no HTTP/network failures. Counts and p95 below exclude verification. |
| `/api/tokenbucket` | `200`: 18, p95 12.53ms; `429`: 10,142, p95 18.13ms. |
| `/api/leakybucket` | `200`: 19, p95 13.10ms; `429`: 10,141, p95 14.89ms. |
| `/api/fixedwindow` | `200`: 19, p95 7.67ms; `429`: 10,141, p95 8.95ms. |
| `/api/slidingwindow` | `200`: 9, p95 4.65ms; `429`: 10,151, p95 0.94ms. |
