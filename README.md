# Rate Limiter Case Study

This is a backend rate limiter implemented in Java and Spring Boot. It uses a **Fixed Window Counter** algorithm and is implemented as a **HandlerInterceptor** mapping to specific controller paths.

## Setup and Run Instructions

### Prerequisites
- Java 17+
- Maven 3.8+

### Running the Application
To start the application locally, run:
```bash
./mvnw spring-boot:run
```
The server will start on `http://localhost:8080`.

### Running Tests
To execute all unit and integration tests, run:
```bash
./mvnw test
```

## Demo API Endpoints
- `GET /api/general`: 20 requests per 60 seconds
- `POST /api/submit`: 5 requests per 60 seconds
- `GET /api/status`: 60 requests per 60 seconds. Returns the caller's current rate limit state.

All endpoints support client identification via the `X-API-Key` header, falling back to the IP address if missing.

## Architecture & Design Thinking

### Interceptor vs Filter
I chose to implement the rate limiter as a `HandlerInterceptor` (Option A).
- **Difference:** A `Filter` (like `OncePerRequestFilter`) intercepts the request early in the lifecycle before it reaches the `DispatcherServlet`, affecting the entire servlet context. An `Interceptor` executes after the request reaches the `DispatcherServlet` and is mapped to specific handler mappings (controllers).
- **Rationale:** Because this rate limiter targets specific endpoints and reads an annotation (`@RateLimit`) placed on controller methods, the `HandlerInterceptor` is the ideal choice. It allows us to seamlessly retrieve the `HandlerMethod` and inspect its annotations during the `preHandle` phase.

### Algorithm Choice: Fixed Window Counter
I chose the **Fixed Window Counter** algorithm (Option A).
- **Why:** The Fixed Window Counter naturally aligns with calculating an exact `X-RateLimit-Reset` timestamp. Since the time is divided into discrete, static windows (e.g., from `1700000000` to `1700000060`), returning the exact epoch timestamp when the client's count drops back to zero is straightforward.
- **Main Weakness:** It is vulnerable to the **burst-at-boundary** phenomenon. A client could potentially exhaust their entire limit at the very end of one window (e.g., 59.9 seconds in) and then immediately exhaust their limit for the next window (e.g., 60.1 seconds in), resulting in processing twice the allowed limit within a very brief time span.
- **Exploitation Scenario:** A malicious actor anticipating a high-traffic drop (like a flash sale) could deliberately time their requests to span the boundary of two windows, double-dipping into the capacity and overwhelming backend services.

### Memory Cleanup Strategy
The client state is stored in an in-memory `ConcurrentHashMap`. To prevent unbounded memory growth over time (e.g., many unique IP addresses hitting the API once and never returning), a `@Scheduled` background task (`MemoryCleanupTask.java`) is used.
- It runs every 10 seconds.
- It iterates through the map and evicts any window entries where `resetAt` is in the past.
- **Rationale:** Lazy evaluation (checking on each request) leaves old entries around if a client never returns. A scheduled task guarantees that memory is freed independently of incoming traffic.

### Distributed Extension
Currently, the state is held in a single JVM's heap. If this were deployed across 3 Spring Boot pods behind a load balancer, each pod would track its own local limits, effectively tripling the actual limit if traffic is distributed randomly.
- **Redesign:** We need a centralized, fast, and atomic data store.
- **External Component:** **Redis**.
- **Implementation:** I would replace the `ConcurrentHashMap` with Redis. To ensure the read-increment-check operation is atomic and prevents race conditions, I would use a Redis Lua script. Alternatively, using a Redis-backed distributed data structure library (like Redisson) could manage the distributed counters or token buckets transparently.

## AI Usage Explanation

**1. Which AI tools you used**
I used Google's Gemini Advanced as an agentic AI assistant.

**2. Example prompts you used**
- "Build a Rate Limiter in Java and Spring Boot... The goal of this assignment is to evaluate your proficiency with Java... Build a configurable rate limiter..."
- "Create a `@RateLimit` annotation and the `RateLimiterService` using a Fixed Window algorithm."

**3. Where AI helped most**
The AI agent was highly effective at quickly scaffolding the Spring Boot project using Spring Initializr, writing the boilerplate `HandlerInterceptor` configuration, and generating comprehensive `MockMvc` integration tests that validate headers and boundary conditions.

**4. What you manually corrected or implemented**
I guided the AI through the architectural decisions, explicitly choosing `HandlerInterceptor` and the Fixed Window counter because they logically fit the assignment's exact header requirements. I also ensured that the `ConcurrentHashMap.compute()` method was used to maintain thread safety during concurrent increments, a detail that requires careful attention.

**5. How you validated correctness**
I validated correctness by writing JUnit 5 integration tests using `MockMvc` that specifically target the N+1 boundary condition (verifying HTTP 429), verify that different clients (via IP/API Key) are tracked independently, and verify the precise presence and formatting of the custom rate-limiting headers.
