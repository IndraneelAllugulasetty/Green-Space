FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

COPY target/project-green-backend-0.0.1-SNAPSHOT.jar app.jar

RUN mkdir -p /app/data/uploads

EXPOSE 8080

ENV JAVA_OPTS=""

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
