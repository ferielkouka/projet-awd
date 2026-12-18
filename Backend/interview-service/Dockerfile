# Atelier "Dockerisation d'un MS" : image construite a partir du .jar produit par "mvn clean install"
FROM eclipse-temurin:17-jre
EXPOSE 8086
ADD target/interview-service-0.0.1-SNAPSHOT.jar app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
