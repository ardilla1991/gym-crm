# Docker task

Services: Main (Gym CRM), Trainer Workload (microservice), the Eureka server (discovery) and the ActiveMQ broker.

Requirements: Docker. All commands run from the project root.

## SubTask 1. Disabled integrations

**1. Dockerfile:** [Dockerfile](Dockerfile), one for all services; the service is chosen by the build argument `MODULE`
(`gym-crm` by default, also `trainer-workload` and `discovery`).

**2. Create the image**
```powershell
docker build -t gym-crm .
```
Another service, for example:
```powershell
docker build --build-arg MODULE=trainer-workload -t trainer-workload .
```

**3. Run the application** (profile `local`, H2, no broker, so its health check is off)
```powershell
docker run --rm -p 8080:8080 -e MANAGEMENT_HEALTH_JMS_ENABLED=false --name gym-crm gym-crm
```

Result: http://localhost:8080/actuator/health shows `UP`, database `H2`.

Stop:
```powershell
docker stop gym-crm
```

## SubTask 2. Enabled integrations

**1. Network configuration:** [docker-compose.yml](docker-compose.yml), network `gym-net`. Services: `postgres` (the database host),
`activemq` (61616, web console 8161), `discovery` (Eureka, 8761), `trainer-workload` (8081-8083) with its database `workload-db`, and `app` (Gym CRM, 8080).
Gym CRM sends the trainings to the microservice through the queue `trainer-workload` (`ACTIVEMQ_URL`). `gym-crm` and `trainer-workload` need the same `JWT_SECRET`: compose gives both one value
(set your own: `$env:JWT_SECRET = "..."` before `docker compose up`).

**2. Run the application with the database** (profile `dev`, PostgreSQL)

First start (empty database), creates the tables and loads `data.sql`; stop it with Ctrl+C after `Started GymApplication`:
```powershell
docker compose run --build --rm app --spring.jpa.hibernate.ddl-auto=create-only
```

Start:
```powershell
docker compose up -d --build
```

Result: http://localhost:8080/actuator/health shows `UP`, database `PostgreSQL`; http://localhost:8761 shows `GYM-CRM` and
`TRAINER-WORKLOAD` registered (a new service is visible to the others after ~30 seconds).

Check the integration: add a training in Gym CRM (`POST /api/v1/trainings`, Swagger UI), then read the month of the trainer in the
microservice (the token is the one that Login returns):
```powershell
curl.exe -H "Authorization: Bearer <token>" http://localhost:8081/api/v1/workloads/Jessica.Wilson/2026/12
```

Stop:
```powershell
docker compose down
```

**Several copies of the microservice**: they share the queue and the database.
```powershell
docker compose up -d --scale trainer-workload=3
```

## SubTask 3. Shell and application logs

Start the containers from SubTask 2 and make a REST call, for example http://localhost:8080/api/v1/health:
```powershell
docker compose up -d
```

**1. Start a shell in the container**
```powershell
docker compose exec app sh
```

**2. Check the application logs in the shell**
```sh
tail -n 30 logs/gym-crm.log
exit
```

Result: the log shows the REST calls with their `txId`. The microservice logs the same `txId` for the message it got from Gym CRM:
```powershell
docker compose logs trainer-workload
```
