# ==============================================================================
# ApplyWise AI - Backend Production Dockerfile
# Multi-stage build for optimal image size and minimal attack surface
# ==============================================================================

# Stage 1: Build the Spring Boot application
FROM maven:3.9.6-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn clean package -DskipTests

# Stage 2: Minimal JRE runtime
FROM eclipse-temurin:21-jre
WORKDIR /app

# Create upload directory for resume PDFs
RUN mkdir -p /app/uploads/resumes

# Copy compiled JAR artifact from build stage
COPY --from=build /app/target/*.jar app.jar

# Expose default Spring Boot port
EXPOSE 8080

# Launch application
ENTRYPOINT ["java", "-jar", "app.jar"]
