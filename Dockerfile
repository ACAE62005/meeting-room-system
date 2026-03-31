FROM node:20-alpine AS frontend-builder
WORKDIR /app/meeting-room-frontend

COPY meeting-room-frontend/package.json meeting-room-frontend/package-lock.json ./
RUN npm ci

COPY meeting-room-frontend/ ./
RUN npm run build

FROM maven:3.9.9-eclipse-temurin-17 AS backend-builder
WORKDIR /app/meeting-room-backend

COPY meeting-room-backend/pom.xml ./
RUN mvn -q -DskipTests dependency:go-offline

COPY meeting-room-backend/src ./src
COPY --from=frontend-builder /app/meeting-room-frontend/dist ./src/main/resources/static

RUN mvn -DskipTests package

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

RUN mkdir -p /app/data

COPY --from=backend-builder /app/meeting-room-backend/target/*.jar /app/app.jar

ENV PORT=8080

EXPOSE 8080
VOLUME ["/app/data"]

CMD ["sh", "-c", "java $JAVA_OPTS -Dserver.port=${PORT} -jar /app/app.jar"]
