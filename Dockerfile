FROM maven:3-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src src
COPY frontend frontend
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre
RUN useradd --system tracker
COPY --from=build /app/target/task-tracker.jar /app.jar
USER tracker
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=70", "-jar", "/app.jar"]
