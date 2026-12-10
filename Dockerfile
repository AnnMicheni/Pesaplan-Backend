# Stage 1: build the jar with Maven
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B -q dependency:go-offline
COPY src src
RUN ./mvnw -B -q package -DskipTests

# Stage 2: run it on a small Java runtime image
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 1001 pesaplan
COPY --from=build /app/target/*.jar app.jar
USER pesaplan
EXPOSE 8080
# DB_URL, DB_USERNAME, DB_PASSWORD and JWT_SECRET come from the host's environment settings.
# Flyway applies any new migrations when the app starts.
ENTRYPOINT ["java", "-jar", "app.jar"]
