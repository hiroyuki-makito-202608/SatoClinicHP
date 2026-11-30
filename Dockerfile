FROM maven:3.9.11-eclipse-temurin-21 AS build

WORKDIR /workspace
COPY backend/.mvn/ backend/.mvn/
COPY backend/mvnw backend/mvnw
COPY backend/pom.xml backend/pom.xml
COPY backend/src/ backend/src/

# Include the existing root-level website in the image without moving its files in the repository.
COPY *.html backend/src/main/resources/static/
COPY assets/ backend/src/main/resources/static/assets/

RUN sed -i 's/\r$//' backend/mvnw && chmod +x backend/mvnw \
    && ./backend/mvnw -f backend/pom.xml -DskipTests package

FROM eclipse-temurin:21-jre-jammy

WORKDIR /app
RUN useradd --system --uid 10001 appuser
COPY --from=build /workspace/backend/target/satoclinic-backend-0.0.1-SNAPSHOT.jar /app/app.jar

ENV SERVER_ADDRESS=0.0.0.0
EXPOSE 10000
USER 10001
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
