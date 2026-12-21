# One Dockerfile for all services: docker build --build-arg MODULE=<gym-crm|trainer-workload|discovery> .
ARG MODULE=gym-crm

FROM maven:3.9-eclipse-temurin-21 AS build
ARG MODULE
WORKDIR /app
COPY pom.xml .
COPY gym-common/pom.xml gym-common/pom.xml
COPY gym-crm/pom.xml gym-crm/pom.xml
COPY discovery/pom.xml discovery/pom.xml
COPY trainer-workload/pom.xml trainer-workload/pom.xml
RUN mvn -q dependency:go-offline
COPY gym-common/src gym-common/src
COPY gym-crm/src gym-crm/src
COPY discovery/src discovery/src
COPY trainer-workload/src trainer-workload/src
RUN mvn -q package -DskipTests -pl ${MODULE} -am

FROM eclipse-temurin:21-jre
ARG MODULE
WORKDIR /app
COPY --from=build /app/${MODULE}/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
