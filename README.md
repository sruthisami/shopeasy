# ShopEasy - User Module

Microservices e-commerce project. This repository holds the **User module**: frontend, API Gateway and User Service,
each in its own folder with its own build file and Dockerfile, plus one `docker-compose.yml` that runs everything.

```
shopeasy/
├── user-ui/              Frontend - React 19 + Vite 7, served by nginx
│   ├── src/
│   ├── package.json
│   └── Dockerfile
├── api-gateway/          Spring Cloud Gateway - single entry point, routing, rate limiting
│   ├── pom.xml
│   ├── src/
│   └── Dockerfile
├── user-service/         Spring Boot 4 (Java 21) - users, auth (JWT), addresses, profiles
│   ├── pom.xml
│   ├── src/
│   └── Dockerfile
├── monitoring/           Prometheus, Grafana and Logstash configuration used by docker-compose
├── docs/                 Run guide, demo guide, technical documentation, learning guide
└── docker-compose.yml    Starts frontend, backend, database, cache, messaging and monitoring
```

## Run everything

Requirements: Docker Desktop (running) and Git.

```bash
git clone <this repository URL>
cd shopeasy
docker compose up -d --build        # first build takes several minutes
```

| Open | Address |
|---|---|
| Website | http://localhost:5173 |
| API Gateway | http://localhost:8080 |
| User Service (direct) | http://localhost:8081 |
| Grafana | http://localhost:3000 (admin / admin) |
| Prometheus | http://localhost:9090 |
| Jaeger (traces) | http://localhost:16686 |

Stop: `docker compose down` (data stays in the Docker volume). Logs: `docker compose logs -f user-service`.

## Services and ports

| Service | Port | Notes |
|---|---|---|
| user-ui | 5173 -> 80 | nginx serves the React build and forwards `/api` to the gateway |
| api-gateway | 8080 | Routes `/api/v1/**` to user-service; Redis-based rate limit on login and password reset |
| user-service | 8081 | REST API, JWT security, Flyway database migrations |
| mysql | 3306 | Database `users_db` |
| redis | 6379 | Cache, one-time codes, refresh tokens, login lockout |
| kafka | 9092 (containers) / 9094 (laptop) | `user-events` and `notifications` topics |
| prometheus / grafana / jaeger | 9090 / 3000 / 16686 | Metrics, dashboards, traces |
| elasticsearch / logstash / kibana | 9200 / - / 5601 | Optional: `docker compose --profile elk up -d` |

## Development without containers for the apps

```bash
docker compose up -d mysql redis kafka prometheus grafana jaeger   # infrastructure only
# then run user-service and api-gateway from STS, and in user-ui/: npm install && npm run dev
```

## Security notes

- The JWT secret and the admin account in `docker-compose.yml` are **development values only**. Set `JWT_SECRET`,
  `ADMIN_EMAIL` and `ADMIN_PASSWORD` as environment variables for any shared environment, and set `LOG_DEV_CODES=false`.
- Never commit `.env` files or real passwords.

More detail: `docs/README-RUN.md` and `docs/SETUP-AND-DEMO.md`.
