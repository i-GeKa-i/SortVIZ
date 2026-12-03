FROM maven:3.9.16-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY pom.xml ./
COPY src/ src/
RUN mvn -B -ntp clean package

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY --from=build /workspace/target/sortviz-1.0.0.jar /app/sortviz.jar
ENV SERVER_ADDRESS=0.0.0.0
EXPOSE 8080
USER 10001:10001
ENTRYPOINT ["java", "-jar", "/app/sortviz.jar"]
