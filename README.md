# Gym CRM

**Docker task: see [DOCKER.md](DOCKER.md).**

REST API for a gym CRM on Spring Boot 4: Spring MVC on embedded Tomcat,
JPA with Hibernate, H2 or PostgreSQL. Requirements: JDK 21, Maven 3.9+; optional Docker or a local PostgreSQL.

## Layers

Maven modules: `gym-crm` (this service), `trainer-workload` (workload microservice), `discovery` (Eureka server), `gym-common` (logging shared by both services). In `gym-crm` the layers are packages.

| Package       | What is there                                                             | Works with                      |
|---------------|---------------------------------------------------------------------------|---------------------------------|
| `api.rest`    | REST controllers, DTOs and their mappers, error handling, logging filters | DTOs outside, models inside     |
| `api`         | `GymFacade`                                                               | models                          |
| `service`     | business logic, model validation                                          | models                          |
| `persistence` | DAOs; JPA entities and mappers                                            | models outside, entities inside |
| `model`       | models: Lombok and validation, no JPA                                     | —                               |

`GymApplication` (the root package) starts Spring Boot. Settings: `gym-crm/src/main/resources/application.yml`.

## Run

Each environment is a Spring profile with its own database (`gym-crm/src/main/resources/application-<profile>.yml`).

**local** (default): H2 in memory, data from `db/data.sql` on every start.
First build the modules once, so that `gym-common` is available to `-pl`: `mvn install -DskipTests`.
```powershell
mvn spring-boot:run -pl gym-crm
```

**dev**: PostgreSQL in Docker.
```powershell
docker compose up -d postgres
mvn spring-boot:run -pl gym-crm "-Dspring-boot.run.profiles=dev"
```
First start on an empty database: add `"-Dspring-boot.run.arguments=--spring.jpa.hibernate.ddl-auto=create"`.

**stg** and **prod**: the database and the token secret come only from environment variables
(for prod the same with `profiles=prod`).
```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/gym_crm"
$env:DB_USERNAME="gym"
$env:DB_PASSWORD="gym"
$env:JWT_SECRET="at-least-32-characters-long-secret"
mvn spring-boot:run -pl gym-crm "-Dspring-boot.run.profiles=stg"
```

stg and prod only validate the schema. A database created before the security changes needs these first:
```sql
ALTER TABLE users ADD COLUMN failed_logins integer DEFAULT 0 NOT NULL;
ALTER TABLE users ADD COLUMN blocked_until timestamp(6) with time zone;
CREATE TABLE revoked_tokens (token_id varchar(36) PRIMARY KEY, expires_at timestamp(6) with time zone NOT NULL);
```
Its passwords are stored as plain text, so they no longer match: a password hashed with BCrypt has to be set for every user.

- Swagger UI: http://localhost:8080/swagger-ui/index.html (**Authorize**: `basicAuth` with a user below for Login, `bearerAuth` with its token)
- OpenAPI JSON: http://localhost:8080/v3/api-docs
- Health check: http://localhost:8080/api/v1/health
- Actuator health: http://localhost:8080/actuator/health; own checks: `trainingTypes` (all training types are in the database), `memory` (heap used below 90%)
- Prometheus metrics: http://localhost:8080/actuator/prometheus; own metrics: `gym_registrations_total` (by role), `gym_trainings_added_total`, `gym_authentication_failures_total`

Users from `data.sql`:

| Username         | Password     | Role    |
|------------------|--------------|---------|
| `Emily.Johnson`  | `Hq5sW1dF6y` | trainee |
| `Michael.Brown`  | `Jp2gK8mT4n` | trainee |
| `David.Miller`   | `Xk3mP9qL2w` | trainer |
| `Jessica.Wilson` | `Rt7vN4bZ8c` | trainer |

```bash
curl -u Emily.Johnson:Hq5sW1dF6y http://localhost:8080/api/v1/login
curl -H "Authorization: Bearer <token from the login response>" http://localhost:8080/api/v1/trainees/Emily.Johnson
```

## Microservices

- `discovery`: Eureka server (port 8761); `gym-crm` (8080) and `trainer-workload` (8081) register in it.
- `trainer-workload` keeps the monthly training minutes of each trainer in an in-memory H2 database (years, months).
  `POST /api/v1/workloads` takes `username`, `firstName`, `lastName`, `isActive`, `trainingDate`, `trainingDuration` (minutes)
  and `actionType` (`ADD` or `DELETE`); `GET /api/v1/workloads/{username}/{year}/{month}` returns the month. Parallel updates of one trainer wait for each other.
- `gym-crm` calls it with Feign (found in Eureka) after the commit: `ADD` when a training is added, `DELETE` for each training
  of a deleted trainee (the only way a training disappears). Trainings from `data.sql` were never sent, so their `DELETE` stops at 0.
- Circuit breaker (Resilience4j) with a fallback: if `trainer-workload` is down or slow, the call is skipped with a WARN
  and the request of the user still succeeds.
- Limitation: a skipped update is only logged and then lost: it is not retried, and the summary stays wrong until the data is
  corrected. A real system needs a retry or an outbox table (the event is saved with the training and sent until it succeeds).
- Both services check the same JWT: `gym-crm` passes the token of the user on, and `trainer-workload` verifies it
  with the same `gym.jwt.secret` (`JWT_SECRET`). The secret must be equal in both.
- The `X-Transaction-Id` of the request goes to `trainer-workload`, so the logs of both services have the same `txId`.
- Shared code (logging filters, logback base) is in `gym-common`.

Swagger UI of the microservice: http://localhost:8081/swagger-ui/index.html (Authorize with the token of a Gym CRM user).

Start: `mvn install -DskipTests` once, then `discovery`, `trainer-workload` and `gym-crm` with `mvn spring-boot:run -pl <module>`
(a new service is visible to the others after ~30 seconds), or all together with Docker: see [DOCKER.md](DOCKER.md).

## Endpoints

Paths, bodies, query parameters and examples are in Swagger UI; paths start with `/api/v1`.
Logout (`POST /api/v1/logout`) is handled by Spring Security, so it is not in Swagger.
Access: registration needs no sign-in; any signed-in user may read any profile and the training types;
the other calls work only for your own username (or `traineeUsername` in the body), otherwise 403.

## Authentication

- Login (HTTP Basic) and registration return a JWT; the other calls need `Authorization: Bearer <token>`.
- The token is signed with `gym.jwt.secret` (HS256, `JWT_SECRET` in stg and prod) and lives `gym.jwt.lifetime` (1 hour).
  It holds the user id: after the profile is deleted it gives 401, even when a new user gets the same username.
- A missing or wrong token gives 401 before any 400 or 403. Password change takes the old password in the body.
- A blocked user gets 429 even with the right password; the block is stored in `users`, so a restart keeps it.
- Logout needs a valid token (401 without it), answers 204 and puts the token id into `revoked_tokens`; other tokens keep working.
- CORS: origins from `gym.cors.allowed-origins` (default `http://localhost:3000`; env `CORS_ALLOWED_ORIGINS`, comma-separated).

## Errors

Every error has the body `{"status": 404, "error": "Not Found", "message": "..."}`; the status codes of each call are in Swagger UI.

## Logging

Logback, `gym-crm/src/main/resources/logback.xml`: the format, the default log levels, the output (console and `logs/gym-crm.log`).
A profile overrides them in `application-<profile>.yml`.

- Every call gets a transactionId (from the `X-Transaction-Id` header or a new UUID); it is in every log line of the call
  and in the response header.
- Each call to `/api/v1` logs `started` and `completed` with status, duration, request and response; 2xx INFO, 4xx WARN, 5xx ERROR.
  Fields listed in `gym.logging.masked-fields` (passwords, tokens, addresses, dates of birth in `gym-crm`) are masked; the `Authorization` header is not logged.
- Line breaks in messages become spaces, so client input can not fake a log line.

## Tests and coverage

```bash
mvn clean install
```

Coverage report: `gym-crm/target/site/jacoco/index.html`.

## Decisions

- Activate/deactivate takes the wanted status (`{"isActive": false}`); the same status again is 409 (the task's "not idempotent").
- PUT replaces the whole profile: an optional field that is not sent becomes empty.
- Training criteria: dates are inclusive, periodFrom after periodTo is 400, a blank name is no filter,
  a name matches the first name or the full name, case-insensitive.
- Names allow only Latin letters, spaces, hyphens and apostrophes: they become the username,
  which must work in HTTP Basic (`:` splits it) and in URL paths.
