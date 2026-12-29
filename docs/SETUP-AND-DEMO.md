# ShopEasy User Service: setup and layer-by-layer demo

This guide covers two things:

1. **Setup:** clone the repository and run everything on a laptop (about 20 minutes the first time, mostly downloads).
2. **Demo:** walk through each layer in build order. Each step says what the layer does, where the code is, what to run and what you should see.

---

## Part 1: Setup

### 1.1 Install once

| Tool | Version | Check |
|---|---|---|
| Git | any recent | `git --version` |
| JDK | 21 (Eclipse Temurin) | `java -version` |
| Docker Desktop | with WSL 2 on Windows | `docker version` |
| Node.js | 20 or newer | `node -v` |
| IDE (optional) | Spring Tool Suite or IntelliJ | |

Maven doesn't need to be installed, because each service has a Maven wrapper (`mvnw` / `mvnw.cmd`).
Plan for about 8 GB RAM. ELK is optional and needs about 1.5 GB more.

### 1.2 Clone

```bash
git clone <repo-url> shopeasy
cd shopeasy
git checkout feature/user-service-module
```

### 1.3 Start the infrastructure

```bash
cd shopeasy
docker compose up -d
docker compose ps
```

Expected: `mysql`, `redis`, `kafka`, `prometheus`, `grafana`, `jaeger` all **running**.
If port 3306 or 6379 is already used by a local MySQL or Redis, stop that first.

### 1.4 Start the backend

Open two terminals:

```bash
# Terminal A
cd user-service
./mvnw spring-boot:run              # Windows: mvnw.cmd spring-boot:run

# Terminal B
cd api-gateway
./mvnw spring-boot:run
```

Wait for `Started UserServiceApplication` and `Started ApiGatewayApplication`.

**From an IDE:** in STS use *File > Import > Existing Maven Projects*. In IntelliJ use *File > Open > pom.xml*. Then run `UserServiceApplication` and `ApiGatewayApplication`.

### 1.5 Start the frontend

```bash
cd user-ui
npm install
npm run dev
```

Open **http://localhost:5173**.

### 1.6 Run the tests

```bash
cd user-service
./mvnw test
```

Expected: `UserServiceTest` 4/4 and `AuthControllerTest` 3/3 pass. The context-load test needs MySQL and Redis running.

---

## Part 2: Layer-by-layer demo

The layers were built in this order: **business logic first, then backend, then frontend, then all dependencies**. The demo follows the same order. Commands use `curl`. On Windows, run them in **cmd** (not PowerShell) or use Postman.

### Layer 1: Project setup

- **What:** Spring Boot 4.2, Java 21, Maven, package `com.shopeasy.userservice`. Each layer added only its own dependencies.
- **Show:** `user-service/pom.xml`. The later dependencies are commented with the step that added them (logging, Kafka, monitoring).
- **Run:** `curl http://localhost:8081/actuator/health`
- **Expect:** `"status":"UP"`

### Layer 2: Database (MySQL, Flyway, JPA/Hibernate)

- **What:**
  - Database per service: `users_db` belongs only to user-service.
  - Flyway creates the tables from versioned scripts.
  - Hibernate only **validates** them (`ddl-auto: validate`).
- **Show:**
  - `src/main/resources/db/migration/V1__*.sql`, `V2__*.sql`
  - `entity/User.java`
  - `repository/UserRepository.java`: `findByEmail` is generated from the method name.
- **Run:**
  ```bash
  docker exec -it shopeasy-mysql-1 mysql -uroot -proot users_db -e "SHOW TABLES; SELECT version, description FROM flyway_schema_history;"
  ```
- **Expect:** `users`, `roles`, `user_roles`, `addresses`, `login_history`, and Flyway versions 1 and 2.

### Layer 3: Business logic

- **What:** `service/UserService.java` holds the rules:
  - unique email and phone
  - BCrypt password hashing
  - default role ROLE_USER
  - soft delete
  - change password checks the current password
- **Show:** `register()` and `softDelete()`. DTOs (`dto/`) keep the password hash out of every response.
- **Run:** `./mvnw -Dtest=UserServiceTest test`
- **Expect:** 4 tests pass. They use JUnit 5 + Mockito with fake repositories, so no database is involved.

### Layer 4: REST API, validation and errors

- **What:**
  - Controllers map HTTP + JSON to service calls.
  - `@Valid` checks input.
  - `GlobalExceptionHandler` returns one JSON error shape: 400, 401, 403, 404, 409, 500.
- **Show:** `controller/AuthController.java` and `exception/GlobalExceptionHandler.java`.
- **Run (through the gateway, port 8080):**
  ```bash
  curl -i -X POST http://localhost:8080/api/v1/auth/register -H "Content-Type: application/json" -d "{\"email\":\"demo@shopeasy.com\",\"password\":\"Demo@1234\",\"firstName\":\"Demo\",\"lastName\":\"User\",\"phone\":\"9876500001\"}"
  ```
- **Expect:**
  - **201** with the new user (no password hash in the JSON).
  - Run it again: **409** "Email already registered".
  - With `"email":"bad"`: **400** with `fieldErrors`.
- **Test:** `./mvnw -Dtest=AuthControllerTest test` gives 3 passes (`@WebMvcTest` + MockMvc).

### Layer 5: Security (Spring Security + JWT)

- **What:**
  - Every endpoint needs a token except register, login and health.
  - Login checks the password with BCrypt and issues an HS256 JWT (15 minutes) with `sub` (user id), `email`, `roles` and `jti`.
  - `/users/me` reads the id from the token, so users only reach their own data.
- **Show:** `config/SecurityConfig.java`, `config/JwtConfig.java`, `service/AuthService.java`.
- **Run:**
  ```bash
  curl -i -X POST http://localhost:8080/api/v1/auth/login -H "Content-Type: application/json" -d "{\"email\":\"demo@shopeasy.com\",\"password\":\"Demo@1234\"}"
  set TOKEN=<paste accessToken>
  curl -i http://localhost:8080/api/v1/users/me -H "Authorization: Bearer %TOKEN%"
  curl -i http://localhost:8080/api/v1/users/me
  ```
- **Expect:** 200 with token, 401 without. A wrong password gives 401 "Invalid email or password" (the same message for a wrong email, to prevent user enumeration).

### Layer 6: Redis (cache, logout, lockout)

- **What:**
  - **Cache-aside:** `GET /users/me` reads Redis first and MySQL only on a miss (10-minute TTL, evicted on edit or delete).
  - **Logout:** the token's `jti` goes on a blacklist until the token expires.
  - **Lockout:** 5 failed logins lock the email for 15 minutes.
- **Show:** `@Cacheable` and `@CacheEvict` in `UserService`, `service/TokenBlacklistService.java`, `service/LoginAttemptService.java`.
- **Run:**
  1. Call `/users/me` twice. The first call prints a `select` in the user-service console; the second prints none.
  2. Check the keys:
     ```bash
     docker exec shopeasy-redis-1 redis-cli KEYS "*"
     ```
  3. Log out, then reuse the token:
     ```bash
     curl -i -X POST http://localhost:8080/api/v1/auth/logout -H "Authorization: Bearer %TOKEN%"
     curl -i http://localhost:8080/api/v1/users/me -H "Authorization: Bearer %TOKEN%"
     ```
  4. Six wrong passwords in a row.
- **Expect:**
  - `users::<id>` in Redis
  - logout 204, then **401 "Token has been revoked"**
  - 401 × 5, then **403** "Too many failed login attempts"

### Layer 7: Logging (SLF4J + Log4j2)

- **What:**
  - The code logs through SLF4J, and Log4j2 is the engine (Logback is excluded).
  - `RequestLoggingFilter` puts a `requestId` (and the tracing `traceId`) on every log line.
  - The console shows readable text; `logs/user-service.log` holds JSON (ECS) for ELK.
- **Show:** `logging/RequestLoggingFilter.java` and the `logging:` block in `application.yml`.
- **Run:** log in once and watch the user-service console.
- **Expect:** lines like `INFO [traceId,requestId] ... Login success userId=1`. The curl response has an `X-Request-Id` header with the same ID.

### Layer 8: Kafka events

- **What:**
  - Every change publishes JSON to topic `user-events`: USER_REGISTERED, USER_LOGGED_IN, USER_UPDATED, PASSWORD_CHANGED, USER_DELETED.
  - `UserEventListener` consumes them as an audit trail.
- **Show:** `event/UserEventPublisher.java`, `event/UserEventListener.java`.
- **Run:**
  ```bash
  docker exec shopeasy-kafka-1 /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic user-events --from-beginning
  ```
- **Expect:** one JSON event per action (Ctrl+C to stop), plus `AUDIT user-event ...` lines in the console.

### Layer 9: API Gateway

- **What:**
  - Spring Cloud Gateway is the single entry point on port 8080 and routes `/api/v1/**` to user-service.
  - It adds `X-Request-Id`.
  - It rate-limits login to 5 requests/second per IP, using Redis.
- **Show:** `api-gateway/src/main/resources/application.yml` and `filter/RequestIdGlobalFilter.java`.
- **Run (cmd):**
  ```bash
  for /L %i in (1,1,20) do @curl -s -o NUL -w "%{http_code} " -X POST http://localhost:8080/api/v1/auth/login -H "Content-Type: application/json" -d "{\"email\":\"x@y.com\",\"password\":\"x\"}"
  ```
- **Expect:** a mix of `401` and **`429`** once the burst limit is reached.

### Layer 10: Frontend (React + Vite)

- **What:** login, registration with a password-strength meter, profile edit, change password, delete account, **address tagging on a map** (current location, click or drag the pin, the address fills in automatically) and login history.
- **Show:** `user-ui/src/pages/` and `user-ui/src/api/client.js` (adds the JWT, logs out on 401).
- **Run:** open http://localhost:5173, then:
  1. Register and log in.
  2. Edit your profile.
  3. Open **Addresses** → "Use my current location" → Save.
  4. Open **Login history**.
  5. Log out.
- **Expect:** each action works, and the address shows its latitude and longitude.

### Layer 11: Docker images

- **What:**
  - Multi-stage Dockerfiles: Maven or Node builds, then a small runtime image running as a non-root user.
  - `docker-compose.yml` runs the infrastructure, with the apps optional.
- **Show:** `user-service/Dockerfile` and `docker-compose.yml` (repository root).
- **Run (optional, needs more RAM):**
  ```bash
  cd shopeasy
  docker compose --profile apps up -d --build
  ```
- **Expect:** `user-service`, `api-gateway` and `user-ui` containers running. The UI is served by nginx on port 5173.

### Layer 12: Monitoring

| Tool | What to show | Where |
|---|---|---|
| Spring Boot Actuator | health with db + redis | http://localhost:8081/actuator/health |
| Micrometer | raw metrics, incl. `shopeasy_login_total` | http://localhost:8081/actuator/prometheus |
| Prometheus | `user-service-local` and `api-gateway-local` targets **UP** | http://localhost:9090/targets |
| Grafana | Dashboards → ShopEasy → *ShopEasy - User Service*: requests/s, p95 latency, status codes, logins, Kafka events, JVM heap, DB pool | http://localhost:3000 (admin/admin) |
| OpenTelemetry + Jaeger | service `api-gateway` → Find Traces → one trace across gateway → user-service → MySQL/Redis | http://localhost:16686 |
| ELK (optional) | `docker compose --profile elk up -d` → Kibana → data view `shopeasy-logs-*` → search a traceId | http://localhost:5601 |

**How they connect:**
- **Metrics:** Actuator + Micrometer → Prometheus → Grafana.
- **Logs:** SLF4J → Log4j2 JSON → Logstash → Elasticsearch → Kibana.
- **Traces:** OpenTelemetry → Jaeger.
- The **same traceId** links all three, so one login can be followed across metrics, logs and traces.

---

## Stop everything

```bash
cd shopeasy
docker compose down          # add -v to also delete the database volume
```

## Troubleshooting

| Problem | Fix |
|---|---|
| `Communications link failure` on startup | MySQL is still starting. Wait 20 s and restart user-service |
| Port 3306 / 6379 already in use | stop the local MySQL/Redis service or old containers (`docker ps`) |
| Kafka warnings in the log | Kafka isn't up yet. User actions still work; events resume when Kafka is running |
| 401 "Token has been revoked" | that token was logged out. Log in again |
| 403 "Too many failed login attempts" | wait 15 min, or `docker exec shopeasy-redis-1 redis-cli DEL login:attempts:<email>` |
| 429 from the gateway | rate limit hit. Wait one second |
