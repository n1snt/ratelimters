This project implements the following rate limiting algorithms in Java Springboot:
- Token bucket
- Leaky bucket
- Fixed window
- Sliding window

Uses in memory store.

Requests flow from interceptor (will utilize the HandleInterceptor) -> controller -> repository (or sample data in this case) and back

Limitations of this implementation:
1. Can't scale these horizontally since limits are not shared
2. Restarts resets limits
3. Client entries don't get flushed so it keeps growing
4. Using global locks which make the implementation slower
5. Somewhat wrong implementation of leaky bucket since it doesn't smooth out the traffic flow?
