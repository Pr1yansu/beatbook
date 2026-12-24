FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /build
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN sh ./mvnw -q -B dependency:go-offline
COPY src src
RUN sh ./mvnw -q -B package -DskipTests
RUN java -Djarmode=tools -jar target/*.jar extract --destination /app && mv /app/*.jar /app/api.jar

FROM eclipse-temurin:21-jre-alpine
RUN adduser -S beatbook
WORKDIR /app
COPY --from=build --chown=beatbook /app ./
RUN chown beatbook /app
USER beatbook
# Starts once without a database and saves the loaded classes, so that every later start skips that work.
RUN DATABASE_URL=jdbc:postgresql://none/none DATABASE_APP_PASSWORD=x DATABASE_OWNER_PASSWORD=x \
    TOKEN_SECRET=only-for-this-build-step-and-not-used-again \
    SPRING_FLYWAY_ENABLED=false SPRING_JPA_HIBERNATE_DDL_AUTO=none \
    SPRING_JPA_DATABASE_PLATFORM=org.hibernate.dialect.PostgreSQLDialect \
    SPRING_JPA_PROPERTIES_HIBERNATE_BOOT_ALLOW_JDBC_METADATA_ACCESS=false \
    java -XX:ArchiveClassesAtExit=api.jsa -Dspring.context.exit=onRefresh -jar api.jar
EXPOSE 8080
ENTRYPOINT ["java", "-XX:SharedArchiveFile=api.jsa", "-XX:MaxRAMPercentage=60", "-jar", "api.jar"]
