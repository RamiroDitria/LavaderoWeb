# Build en una imagen con Maven; la imagen final solo lleva el JRE y el jar.
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
# Las dependencias se cachean aparte del código: un cambio en src/ no vuelve a bajar todo.
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
# Usuario sin privilegios: si alguien se escapa del proceso, no es root.
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /app/target/*.jar app.jar
USER app
EXPOSE 8080
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
