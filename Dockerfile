FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q package -DskipTests

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/classes ./classes
COPY --from=build /app/target/lib ./lib
# Overridden per service in docker-compose.yml
ENV MAIN_CLASS=com.college.api.ApiServer
CMD ["sh", "-c", "java -cp 'classes:lib/*' $MAIN_CLASS"]
