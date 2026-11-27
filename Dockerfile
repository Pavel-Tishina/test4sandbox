#############
# backend   #
#############
FROM maven:3.9-eclipse-temurin-25 AS build

WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:25-jre

LABEL maintainer="test4sandbox"
WORKDIR /app
COPY --from=build /app/target/test4sandbox-*.jar test4sandbox.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "test4sandbox.jar"]
