
FROM maven:3.9.6-eclipse-temurin-21 AS build

WORKDIR /app


COPY pom.xml .
COPY projest-model ./projest-model
COPY projest-repo-mem ./projest-repo-mem
COPY projest-app ./projest-app


RUN mvn -q -e -B dependency:go-offline


RUN mvn -q -e -B -DskipTests clean package


FROM eclipse-temurin:21-jre

WORKDIR /app


COPY --from=build /app/projest-app/target/*.jar app.jar

EXPOSE 9091


ENTRYPOINT ["java", "-jar", "app.jar"]
