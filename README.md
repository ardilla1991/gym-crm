# Gym CRM

REST API for a gym CRM on Spring Boot 4 and the `trainer-workload` microservice that counts the monthly training minutes
of the trainers. Spring MVC on embedded Tomcat, JPA with Hibernate, H2 or PostgreSQL, Eureka, ActiveMQ, JWT.
Requirements: JDK 21, Maven 3.9+; optional Docker or a local PostgreSQL.

All services in Docker: see [DOCKER.md](DOCKER.md).

## Layers

Maven modules: `gym-crm` (this service), `trainer-workload` (workload microservice), `discovery` (Eureka server), `gym-common` (logging and queue names shared by both services). In `gym-crm` the layers are packages.

| Package       | What is there                                                             | Works with                      |
|---------------|---------------------------------------------------------------------------|---------------------------------|
| `api.rest`    | REST controllers, DTOs and their mappers, error handling, logging filters | DTOs outside, models inside     |
| `api`         | `GymFacade`                                                               | models                          |
| `service`     | business logic, model validation                                          | models                          |
| `persistence` | DAOs; JPA entities and mappers                                            | models outside, entities inside |
| `model`       | models: Lombok and validation, no JPA                                     | —                               |

`GymApplication` (the root package) starts Spring Boot. Settings: `gym-crm/src/main/resources/application.yml`.
`trainer-workload` has the same layers (`api` with the REST controller and the queue listener, `service`, `persistence`, `model`)
and `security` (the JWT check).

## Run

Each environment is a Spring profile with its own database (`gym-crm/src/main/resources/application-<profile>.yml`).

**local** (default): H2 in memory, data from `db/data.sql` on every start.
First build the modules once, so that `gym-common` is available to `-pl`; then start the services, each in its own terminal:
```powershell
docker compose up -d activemq
mvn install -DskipTests
mvn spring-boot:run -pl discovery
mvn spring-boot:run -pl trainer-workload
mvn spring-boot:run -pl gym-crm
```
The other profiles below start only `gym-crm`.

**dev**: PostgreSQL in Docker.
```powershell
docker compose up -d postgres activemq
mvn spring-boot:run -pl gym-crm "-Dspring-boot.run.profiles=dev"
```
First start on an empty database: add `"-Dspring-boot.run.arguments=--spring.jpa.hibernate.ddl-auto=create"`.

**stg** and **prod**: the database, the broker and the token secret come only from environment variables
(for prod the same with `profiles=prod`).
```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/gym_crm"
$env:DB_USERNAME="gym"
$env:DB_PASSWORD="gym"
$env:ACTIVEMQ_URL="tcp://localhost:61616"
$env:ACTIVEMQ_USER="gym"
$env:ACTIVEMQ_PASSWORD="gym"
$env:JWT_SECRET="at-least-32-characters-long-secret"
mvn spring-boot:run -pl gym-crm "-Dspring-boot.run.profiles=stg"
```
`trainer-workload` has the profiles `stg` and `prod` too: they need `ACTIVEMQ_*`, `JWT_SECRET` and `DB_*` of its own database.

stg and prod only validate the schema. A database created before the security changes needs these first:
```sql
ALTER TABLE users ADD COLUMN failed_logins integer DEFAULT 0 NOT NULL;
ALTER TABLE users ADD COLUMN blocked_until timestamp(6) with time zone;
CREATE TABLE revoked_tokens (token_id varchar(36) PRIMARY KEY, expires_at timestamp(6) with time zone NOT NULL);
```
Passwords saved as plain text in such a database are not accepted: set a BCrypt hash for every user.

`gym-crm` (8080):
- Swagger UI: http://localhost:8080/swagger-ui/index.html (**Authorize**: `basicAuth` with a user below for Login, `bearerAuth` with its token)
- OpenAPI JSON: http://localhost:8080/v3/api-docs
- Health check: http://localhost:8080/api/v1/health
- Actuator health: http://localhost:8080/actuator/health (`DOWN` without the broker); own checks: `trainingTypes` (all training types are in the database), `memory` (heap used below 90%)
- Prometheus metrics: http://localhost:8080/actuator/prometheus; own metrics: `gym_registrations_total` (by role), `gym_trainings_added_total`, `gym_authentication_failures_total`

`trainer-workload` (8081), no actuator:
- Swagger UI: http://localhost:8081/swagger-ui/index.html (**Authorize**: `bearerAuth` with a token from the Login of `gym-crm`)
- OpenAPI JSON: http://localhost:8081/v3/api-docs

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

Ports: `discovery` 8761, `gym-crm` 8080, `trainer-workload` 8081 (8081-8083 in Docker), ActiveMQ 61616 (web console http://localhost:8161, `admin` / `admin`).
`JWT_SECRET` must be the same in both services (the local default is).

`gym-crm` sends the workload changes to the queue `trainer-workload`; while `trainer-workload` is down, they wait there.

- A message without required information goes to `trainer-workload.DLQ` (the reason is in `errorReason`),
  a message that fails to be processed goes to `ActiveMQ.DLQ` after redeliveries.
- Trainings from `data.sql` were never sent, so a `DELETE` for them stops at 0.
- Scaling: a copy of `trainer-workload` reads the queue with up to 5 consumers; several copies need a shared database
  (see [DOCKER.md](DOCKER.md)). Messages of one trainer are processed in order (`JMSXGroupID`).
- Limitations: an update is lost if the broker is down, and counted twice if delivered twice.
- Locally the data of `trainer-workload` is in memory: a restart empties it.

## Endpoints

Paths, bodies, query parameters and examples are in Swagger UI; paths start with `/api/v1`.

Logout (`POST /api/v1/logout`) is handled by Spring Security, so it is not in Swagger.
Access: registration needs no sign-in; any signed-in user may read any profile and the training types;
the other calls work only for your own username (or `traineeUsername` in the body), otherwise 403.

## Authentication

The calls and their status codes are in Swagger UI; what Swagger does not show:

- The token is signed by `gym-crm` with `gym.jwt.secret` (HS256, `JWT_SECRET` in stg and prod) and lives `gym.jwt.lifetime` (1 hour).
  It holds the user id: after the profile is deleted it gives 401, even when a new user gets the same username.
- A blocked user gets 429 even with the right password; the block is stored in `users`, so a restart keeps it.
- Logout puts the token id into `revoked_tokens`; other tokens keep working.

## Errors

Both services: every error has the body `{"status": 404, "error": "Not Found", "message": "..."}`; the status codes of each call are in Swagger UI.

## Logging

The same in both services; the filters and the format are in `gym-common`. Logback, `src/main/resources/logback.xml` of a service:
the default log levels, the output (console and `logs/<service>.log`). In `gym-crm` a profile overrides them in `application-<profile>.yml`.

- Every call gets a transactionId (from the `X-Transaction-Id` header or a new UUID); it is in every log line of the call
  and in the response header. The workload message carries it to `trainer-workload`.
- Each call to `/api/v1` logs `started` and `completed` with status, duration, request and response; 2xx INFO, 4xx WARN, 5xx ERROR.
  Fields listed in `gym.logging.masked-fields` (passwords, tokens, addresses, dates of birth in `gym-crm`) are masked; the `Authorization` header is not logged.
- Line breaks in messages become spaces, so client input can not fake a log line.

## Tests and coverage

```bash
mvn clean verify
```

Coverage reports (JaCoCo): `gym-crm/target/site/jacoco/index.html`, `trainer-workload/target/site/jacoco/index.html`,
`gym-common/target/site/jacoco/index.html`.

## Decisions

- Activate/deactivate takes the wanted status (`{"isActive": false}`); the same status again is 409 (the task's "not idempotent").
- PUT replaces the whole profile: an optional field that is not sent becomes empty.
- Training criteria: dates are inclusive, periodFrom after periodTo is 400, a blank name is no filter,
  a name matches the first name or the full name, case-insensitive.
- Names allow only Latin letters, spaces, hyphens and apostrophes: they become the username,
  which must work in HTTP Basic (`:` splits it) and in URL paths.
