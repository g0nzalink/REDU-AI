FROM node:22-alpine AS interfaz
WORKDIR /app
COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci
COPY frontend/ ./
RUN npm run build

FROM eclipse-temurin:21-jdk AS construccion
WORKDIR /app
COPY backend/.mvn .mvn
COPY backend/mvnw backend/pom.xml ./
RUN ./mvnw -q -B dependency:go-offline
COPY backend/src src
COPY --from=interfaz /app/dist src/main/resources/static
# Las pruebas necesitan Docker, así que se ejecutan en CI y no aquí.
RUN ./mvnw -q -B package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system redu
COPY --from=construccion /app/target/redu.jar redu.jar
COPY iniciar.sh iniciar.sh
USER redu
# Deja sitio para lo que Java usa fuera del heap: cabe en 512 MB.
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=45 -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss512k"
EXPOSE 8080
ENTRYPOINT ["sh", "iniciar.sh"]
