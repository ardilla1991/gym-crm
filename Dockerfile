FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY gym-common/pom.xml gym-common/pom.xml
COPY gym-crm/pom.xml gym-crm/pom.xml
COPY discovery/pom.xml discovery/pom.xml
COPY trainer-workload/pom.xml trainer-workload/pom.xml
RUN mvn -q dependency:go-offline
COPY gym-common/src gym-common/src
COPY gym-crm/src gym-crm/src
RUN mvn -q package -DskipTests -pl gym-crm -am

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/gym-crm/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
