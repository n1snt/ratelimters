| Item | Details |
| --- | --- |
| Run | Start Redis with `docker compose up -d`, the API with `./mvnw spring-boot:run`, then `k6 run scripts/load-test.js`. No configured Redis data volume or AOF persistence. |
| Settings | Defaults: localhost:8080, 20 users, 60s load, 100ms pause per user between visits to all four APIs; about 3 minutes including verification. Override: `k6 run -e BASE_URL=http://localhost:8080 -e VUS=20 -e DURATION=60s scripts/load-test.js`. |
| Rate-limit checks | 10 requests per 60s per source IP. Cool down 61s; burst 20 per API: ten `200`s, ten `429`s. Validate remaining capacity, `Retry-After` (1–60s), error JSON, and recovery after 61s. Avoid fixed-window boundaries. |
| Pass criteria | All checks pass; no unexpected HTTP/network failures; both statuses observed per API under load; p95 <500ms separately for `200` and `429`. Failures exit nonzero and invalid `429` responses log their API and headers. |
| Redis correctness | HTTP smoke test: two app processes share ten admissions per API; all four APIs return `503` with Redis stopped. |
| Local Redis run (2026-11-27) | **PASS:** all 188,512 checks passed. 37,680 load requests in 60s (~628/s); no HTTP/network failures. Java 21, Redis 8 in Docker, API on localhost:8081 (`-e BASE_URL=http://localhost:8081`); 8080 was occupied. Counts and p95 below exclude verification. |
| `/api/tokenbucket` | `200`: 18, p95 32.61ms; `429`: 9,402, p95 26.06ms. |
| `/api/leakybucket` | `200`: 18, p95 12.92ms; `429`: 9,402, p95 16.16ms. |
| `/api/fixedwindow` | `200`: 19, p95 11.92ms; `429`: 9,401, p95 11.66ms. |
| `/api/slidingwindow` | `200`: 9, p95 17.83ms; `429`: 9,411, p95 8.62ms. |
