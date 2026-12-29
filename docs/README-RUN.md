# ShopEasy User Service - how to run and test

## What runs where

| Part | Port | How it runs |
|---|---|---|
| user-ui (React + Vite) | 5173 | `npm run dev` in `user-ui` |
| api-gateway (Spring Cloud Gateway) | 8080 | IntelliJ: `ApiGatewayApplication` |
| user-service (Spring Boot) | 8081 | IntelliJ: `UserServiceApplication` |
| MySQL / Redis / Kafka | 3306 / 6379 / 9094 | Docker (this folder) |
| Prometheus | 9090 | Docker |
| Grafana | 3000 (admin / admin) | Docker |
| Jaeger (traces) | 16686 | Docker |
| Elasticsearch / Kibana (optional) | 9200 / 5601 | Docker, profile `elk` |

Request path: **Browser -> user-ui (5173) -> api-gateway (8080) -> user-service (8081) -> Redis (cache) -> MySQL**.
Every write also sends a Kafka event. Every hop writes logs with the same trace ID.

## 1. Start the infrastructure

The old single `mysql` and `redis` containers use the same ports, so remove them first (test data only):

```
docker rm -f mysql redis
cd shopeasy
docker compose up -d
docker compose ps
```

All 6 services should say `running`.

## 2. Start the backend (IntelliJ)

1. Run `UserServiceApplication` (user-service). Wait for `Started UserServiceApplication`.
2. Run `ApiGatewayApplication` (api-gateway). Wait for `Started ApiGatewayApplication`.

## 3. Start the frontend

```
cd user-ui
npm install
npm run dev
```

Open http://localhost:5173

## 4. Test checklist

| # | Check | Expected |
|---|---|---|
| 1 | http://localhost:8081/actuator/health | `UP`, with db + redis `UP` |
| 2 | http://localhost:8080/actuator/health | gateway `UP` |
| 3 | UI: Register | account created, redirected to login |
| 4 | UI: Log in | Profile page with your name |
| 5 | UI: Edit details, change password | "Saved" / "Password changed" |
| 6 | UI: Addresses -> "Use my current location" or click the map -> Save | address listed with coordinates |
| 7 | UI: Login history | successful + failed attempts with IP and browser |
| 8 | UI: wrong password 6 times | 6th says "Too many failed login attempts" |
| 9 | UI: Log out, press Back, refresh | sent to login (token revoked) |
| 10 | Kafka: `docker exec shopeasy-kafka-1 /opt/kafka/bin/kafka-console-consumer.sh --bootstrap-server localhost:9092 --topic user-events --from-beginning` | JSON events: USER_REGISTERED, USER_LOGGED_IN, ... (Ctrl+C to stop) |
| 11 | IntelliJ console | `AUDIT user-event ...` lines from the Kafka listener |
| 12 | http://localhost:9090/targets | `user-service-local` and `api-gateway-local` **UP** (the `-container` ones are DOWN unless you use the `apps` profile) |
| 13 | http://localhost:3000 -> Dashboards -> ShopEasy -> ShopEasy - User Service | panels moving while you use the UI |
| 14 | http://localhost:16686 -> Service `api-gateway` -> Find Traces | one trace = gateway -> user-service -> MySQL/Redis |
| 15 | Rate limit: run the login 15 times quickly through port 8080 | some return **429** |

## 5. Optional: ELK (needs about 1.5 GB free RAM)

Stop Grafana/Jaeger first if memory is low (`docker compose stop grafana jaeger`), then:

```
docker compose --profile elk up -d
```

Kibana: http://localhost:5601 -> Stack Management -> Data Views -> create `shopeasy-logs-*` (time field `@timestamp`) -> Discover.
Search for a trace ID or `message: "Login success"`.

## 6. Optional: everything in containers

```
docker compose --profile apps up -d --build
```

UI on http://localhost:5173 (nginx), gateway 8080, user-service 8081. Needs more RAM.

## How the monitoring tools fit together

- **SLF4J** - logging API used in the code (`log.info(...)`).
- **Log4j2** - engine behind SLF4J; console text + JSON (ECS) file `logs/user-service.log`.
- **ELK** - Logstash reads the JSON file -> Elasticsearch stores it -> Kibana searches it.
- **Spring Boot Actuator** - `/actuator/health`, `/actuator/prometheus`.
- **Micrometer** - collects metrics (requests, latency, JVM, DB pool, custom `shopeasy_login_total`, `shopeasy_user_events_total`).
- **Prometheus** - pulls `/actuator/prometheus` every 15 s. **Grafana** - dashboards on top of Prometheus.
- **OpenTelemetry** - traces every request across gateway and user-service, exports to **Jaeger**; the same `traceId` is printed in every log line, linking logs, metrics and traces.
