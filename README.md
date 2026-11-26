This project implements the following rate limiting algorithms in Java Springboot:
- Token bucket
- Leaky bucket
- Fixed window
- Sliding window

Uses Redis for shared rate-limit state. Each decision, state update, and TTL is atomic in a Lua script; Java locks are not needed. Keys are isolated by algorithm, endpoint, and client IP, and scripts use Redis server time.

Run locally:
```sh
docker compose up -d
./mvnw spring-boot:run
```

Redis defaults to `localhost:6379`. Override with Spring's `SPRING_DATA_REDIS_HOST`, `SPRING_DATA_REDIS_PORT`, or `SPRING_DATA_REDIS_URL` (including credentials/TLS when needed). Connection/read timeouts are 1s. Redis failures reject requests with `503`; exhausted quotas return `429`.

Load test: `k6 run scripts/load-test.js`; Redis results are in [docs/performance_v2.md](docs/performance_v2.md), with the original in-memory results in [docs/performance.md](docs/performance.md).

Compose has no configured data volume or AOF persistence; this is a local learning project. Quotas survive application restarts, but Redis data persistence is not guaranteed. TTLs remove idle state after full refill/drain or window expiry; rejected requests do not prolong fixed/sliding windows.

Requests flow from interceptor (will utilize the HandleInterceptor) -> controller -> repository (or sample data in this case) and back

Limitations of the original in-memory implementation (1–4 are addressed above):
1. Can't scale these horizontally since limits are not shared
2. Restarts resets limits
3. Client entries don't get flushed so it keeps growing
4. Using global locks which make the implementation slower
5. Somewhat wrong implementation of leaky bucket since it doesn't smooth out the traffic flow?

Redis addresses these by:
1. Share limits across pods/instances
2. Persisting limits on restarts
3. Add ttl for client entries
4. Running each full decision atomically in Lua, without global Java locks

Remaining limitations: IP-based quotas still group users behind NAT/proxies. Leaky bucket is an admission limiter, not a request queue that smooths processing. Fixed windows still permit bursts across a boundary.

Tradeoff:
1. Network round trip
2. Dependency on availablity of redis
