# Image construite à partir du .jar produit par "mvn clean install" (même principe que les autres services)
FROM eclipse-temurin:17-jre
EXPOSE 8082
ADD target/cv-service-1.0.0.jar app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
