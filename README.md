# Rate Limiter Service

A standalone, production-ready Rate Limiter
microservice built with Spring Boot and Redis.
Any application can plug into this service to
rate limit their APIs without implementing the
logic themselves.

---

## What Problem Does This Solve?

In large-scale systems like Swiggy, Amazon, or
Stripe, multiple services need rate limiting.
Instead of every team implementing rate limiting
separately, this service provides a centralized
solution — just like AWS API Gateway's rate
limiting feature.

---

## Tech Stack

- **Java 21**
- **Spring Boot 3.5**
- **MySQL** — stores clients, rules, request logs
- **Redis** — stores counters for rate limiting
- **JWT** — secures all API endpoints
- **Docker** — runs Redis locally
- **JUnit 5 + Mockito** — unit tests

---

## Three Rate Limiting Algorithms

### 1. Fixed Window
Allows N requests per fixed time window.
Simple but has boundary burst vulnerability.

### 2. Sliding Window
Tracks requests in a rolling time window.
More accurate, eliminates boundary issues.

### 3. Token Bucket
Tokens refill over time. Supports burst traffic.
Used by AWS, Stripe, and Uber in production.

---

## Architecture
Client App → Rate Limiter Service → Redis
\
↓
\
MySQL
\
(logs + rules)
---

## How It Works

1. **Swiggy registers** → gets API key + JWT token
2. **Swiggy sets rules** → max 5 requests per 60s
   on /login using Token Bucket
3. **Customer hits Swiggy** → Swiggy calls our
   service with userId + endpoint
4. **We check Redis** → allowed or blocked in
   milliseconds
5. **We log to MySQL** → for analytics

---

## API Endpoints

| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| POST | /api/register | None | Register client |
| POST | /api/rules | JWT | Create rate limit rule |
| POST | /api/check | JWT | Check if request allowed |
| GET | /api/health | None | Health check |

---

## Request/Response Examples

### Register Client

POST /api/register
\
```json
Request:

{
  "name": "Swiggy",
  "email": "dev@swiggy.com",
  "password": "password123"
}

Response:
{
  "name": "Swiggy",
  "email": "dev@swiggy.com",
  "apiKey": "abc123...",
  "jwtToken": "eyJhbG...",
  "message": "Client registered successfully!"
}
```

### Check Rate Limit
```json
POST /api/check
Authorization: Bearer eyJhbG...

{
  "apiKey": "abc123...",
  "userId": "customer_abc",
  "endpoint": "/login"
}

Response (allowed):
{
  "allowed": true,
  "remainingRequests": 4,
  "resetAfterSeconds": 45,
  "message": "Request allowed"
}

Response (blocked):
{
  "allowed": false,
  "remainingRequests": 0,
  "resetAfterSeconds": 15,
  "message": "Rate limit exceeded. Try after 15 seconds"
}
```

---

## Key Design Decisions

**Why Redis over MySQL for counters?**
Redis operates in RAM with microsecond response
times. Rate limiting needs to be checked on every
single request so speed is critical.

**Why atomic INCR operation?**
Redis INCR is atomic — safe for distributed
environments where multiple servers check limits
simultaneously. No race conditions possible.

**Why fail open when Redis is down?**
Better to allow a few extra requests than to block
all users because Redis crashed. Availability over
strict limiting during outages.

**Why a standalone service over library?**
Eliminates code duplication across microservices.
Bug fixes happen in one place. Provides centralized
analytics and configuration.

---

## Running Locally

### Prerequisites
- Java 21
- MySQL
- Docker

### Steps

1. Clone the repository
```bash
git clone https://github.com/yourusername/rate-limiter-service
```

2. Start Redis via Docker
```bash
docker run -d -p 6379:6379 --name redis-ratelimiter redis
```

3. Create MySQL database
```sql
CREATE DATABASE rate_limiter_db;
```

4. Copy properties template
```bash
cp src/main/resources/application-template.properties 
   src/main/resources/application.properties
```

5. Update application.properties with your credentials

6. Run the application
```bash
./mvnw spring-boot:run
```

---

## Running Tests

```bash
./mvnw test
```

All 16 unit tests cover:
- Normal flow for all 3 algorithms
- Rate limit exceeded scenarios
- Redis down edge cases
- Remaining requests calculation

---

## Project Structure
src/main/java/com/ratelimiter/
\
├── config/
\
│   ├── RedisConfig.java
\
│   └── SecurityConfig.java
\
├── controller/
\
│   └── RateLimiterController.java
\
├── dto/
\
│   ├── RegisterClientRequest.java
\
│   ├── RegisterClientResponse.java
\
│   ├── CreateRuleRequest.java
\
│   ├── RateLimitCheckRequest.java
\
│   ├── RateLimitCheckResponse.java
\
│   └── RuleResponse.java
\
├── exception/
\
│   ├── ErrorResponse.java
\
│   └── GlobalExceptionHandler.java
\
├── model/
\
│   ├── Client.java
\
│   ├── RateLimitRule.java
\
│   └── RequestLog.java
\
├── repository/
\
│   ├── ClientRepository.java
\
│   ├── RateLimitRuleRepository.java
\
│   └── RequestLogRepository.java
\
├── security/
\
│   ├── JwtFilter.java
\
│   └── JwtUtil.java
\
└── service/
\
├── ClientService.java
\
├── RateLimiterService.java
\
└── algorithms/
\
├── RateLimiterAlgorithm.java
\
├── FixedWindowLimiter.java
\
├── SlidingWindowLimiter.java
\
└── TokenBucketLimiter.java
---

## Author

**Samrudhi K V**

- LinkedIn:linkedin.com/in/samrudhi-k-v-17ba78266
- GitHub: github.com/samrudhikv31