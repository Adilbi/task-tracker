FROM maven:3-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src src
COPY frontend frontend
RUN mvn -B -q -DskipTests package \
    && java -Djarmode=tools -jar target/task-tracker.jar extract --destination /out

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /out .
# Пробный запуск без базы записывает кеш классов: на слабом сервере старт заметно быстрее
RUN java -XX:+UseSerialGC -XX:ArchiveClassesAtExit=app.jsa -Dspring.context.exit=onRefresh \
    -Dspring.datasource.url=jdbc:postgresql://localhost:1/none -Dspring.flyway.enabled=false -Dspring.jpa.hibernate.ddl-auto=none \
    -Dspring.jpa.properties.hibernate.boot.allow_jdbc_metadata_access=false \
    -Dspring.jpa.database-platform=org.hibernate.dialect.PostgreSQLDialect \
    -Dspring.session.jdbc.platform=postgresql -Dspring.session.jdbc.initialize-schema=never \
    -jar task-tracker.jar \
    && useradd --system tracker
USER tracker
EXPOSE 8080
ENTRYPOINT ["java", "-XX:SharedArchiveFile=app.jsa", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-XX:MaxRAMPercentage=50", "-Xss512k", "-jar", "task-tracker.jar"]
