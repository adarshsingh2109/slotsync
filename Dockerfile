# Stage 1: Build the application
FROM eclipse-temurin:25-jdk-noble AS build

WORKDIR /build

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./

RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

COPY src/main/ src/main/

RUN --mount=type=cache,target=/root/.m2 \
    ./mvnw -B -DskipTests package

# Stage 2: Run the application
FROM eclipse-temurin:25-jre-noble

WORKDIR /app

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --gid 10001 slotsync \
    && useradd --uid 10001 --gid 10001 slotsync

COPY --from=build /build/target/*.jar app.jar

USER slotsync

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]