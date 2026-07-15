# Build with Maven Wrapper on Temurin 21
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace

COPY .mvn ./.mvn
COPY mvnw pom.xml ./
COPY src ./src

RUN chmod +x mvnw \
 && ./mvnw -B -DskipTests package

# Run the examples demo
FROM eclipse-temurin:21-jdk-alpine
WORKDIR /workspace

COPY --from=build /root/.m2 /root/.m2
COPY --from=build /workspace /workspace

RUN chmod +x mvnw

CMD ["./mvnw", "-q", "exec:java", "-Dexec.mainClass=com.challenge.notifications.examples.NotificationExamples"]
