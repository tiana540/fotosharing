# --- Étape 1 : Build de l'application avec Maven ---
FROM docker.io/library/eclipse-temurin:17-jdk AS build
WORKDIR /app

COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

COPY src src
RUN ./mvnw clean package -DskipTests -B

# --- Étape 2 : Runtime léger ---
FROM docker.io/library/eclipse-temurin:17-jre
WORKDIR /app

RUN mkdir -p /app/storage
COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75.0"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]