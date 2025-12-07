
FROM maven:3.9.6-eclipse-temurin-21 AS build

WORKDIR /app

# Copy project (multi-module)
COPY pom.xml .
COPY projest-model ./projest-model
COPY projest-repo-mem ./projest-repo-mem
COPY projest-app ./projest-app

# Download dependencies (caching)
RUN mvn -q -e -B dependency:go-offline

# Build project
RUN mvn -q -e -B -DskipTests clean package


FROM eclipse-temurin:21-jre

WORKDIR /app

# Copy final JAR
COPY --from=build /app/projest-app/target/*.jar app.jar

# Expose the port your Spring Boot app uses
EXPOSE 9091

# Default command (no override of port)
ENTRYPOINT ["java", "-jar", "app.jar"]
