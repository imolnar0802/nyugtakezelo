FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY gradlew settings.gradle build.gradle checkstyle.xml ./
COPY gradle gradle
RUN chmod +x gradlew && ./gradlew --no-daemon dependencies > /dev/null
COPY src src
RUN ./gradlew --no-daemon bootJar -x test

FROM eclipse-temurin:21-jre-alpine

RUN addgroup -g 1000 appgroup && adduser -D -u 1000 -G appgroup appuser

WORKDIR /app

COPY --from=build /workspace/build/libs/*.jar app.jar

ENV SZAMLAZZ_URL=https://www.szamlazz.hu/szamla/
ENV SZAMLAZZ_PDF_DOWNLOAD=false

ENV SPRING_DATASOURCE_URL=jdbc:h2:file:/app/data/receipts
RUN mkdir -p /app/data && chown -R appuser:appgroup /app
VOLUME /app/data

EXPOSE 8080

USER appuser

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
