FROM maven:3.9.11-eclipse-temurin-25 AS build

WORKDIR /app

# Configure Maven mirror
COPY settings.xml /root/.m2/settings.xml

COPY pom.xml .
COPY src ./src

# Build Spring Boot application
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:25-jre

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

EXPOSE 3333

ENTRYPOINT ["java", "-jar", "app.jar"]
