# The API as a container. Built for the server's own CPU, so it works on Oracle's ARM machines as well as x86.
FROM eclipse-temurin:17-jdk AS build
WORKDIR /src
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -q -B dependency:go-offline
COPY src src
RUN ./mvnw -q -B -DskipTests package

FROM eclipse-temurin:17-jre
RUN useradd --system app && mkdir -p /data/reports && chown -R app /data
WORKDIR /app
COPY --from=build /src/target/*.jar app.jar
COPY --chmod=755 docker-start.sh /usr/local/bin/medivyn-api
ENV REPORTS_DIR=/data/reports
EXPOSE 8080
ENTRYPOINT ["/usr/local/bin/medivyn-api"]
CMD ["java", "-XX:MaxRAMPercentage=60", "-jar", "app.jar"]
