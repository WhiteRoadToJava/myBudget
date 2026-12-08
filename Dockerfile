# Stage 1: Build
FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /app

COPY . .

RUN chmod +x ./mvnw && ./mvnw clean package -DskipTests

# Stage 2: Production
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

# a fixed id (1001), so a host folder or volume can be given to it: chown -R 1001:1001 <folder>
RUN addgroup -S -g 1001 spring && adduser -S -u 1001 -G spring spring \
    && mkdir -p /app/uploads && chown spring:spring /app/uploads
# receipt images; mount a persistent volume here, or every new deploy starts without them
ENV UPLOAD_DIR=/app/uploads
ENV LANG=C.UTF-8
VOLUME /app/uploads
USER spring

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]