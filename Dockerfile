FROM eclipse-temurin:24-jdk-alpine AS build

WORKDIR /workspace

COPY gradlew build.gradle settings.gradle ./
COPY gradle gradle
RUN sh ./gradlew --no-daemon help

COPY src src
RUN sh ./gradlew --no-daemon bootJar

FROM eclipse-temurin:24-jre-alpine

WORKDIR /app

ENV APP_ENV=prod \
    JAVA_OPTS=""

COPY --from=build /workspace/build/libs/*.jar app.jar

EXPOSE 7070

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
