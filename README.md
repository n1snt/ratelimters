This project implements the following rate limiting algorithms in Java Springboot:
- Token bucket
- Leaky bucket
- Fixed window
- Sliding window

Uses in memory store.

Requests flow from interceptor (will utilize the HandleInterceptor) -> controller -> repository (or sample data in this case) and back
