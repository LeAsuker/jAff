FROM maven:4.0.0-rc-7-eclipse-temurin-27 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B package -DskipTests

FROM eclipse-temurin:27-jre
WORKDIR /app
RUN mkdir /data && chown 10001:10001 /data
COPY --from=build --chown=10001:10001 /app/target/jaff-0.1.0.jar /app/app.jar
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
