# Etapa 1: Compilar y empaquetar el WAR con Maven + JDK 21
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B package -DskipTests

# Etapa 2: Runtime liviano con Apache Tomcat 10.1 (Jakarta Servlet 6.0 / JDK 21)
FROM tomcat:10.1-jdk21-temurin-jammy

# Deshabilitar puerto de shutdown 8005 (en Docker se detiene por SIGTERM y evita que Render lo detecte como puerto HTTP)
RUN sed -i 's/port="8005"/port="-1"/' /usr/local/tomcat/conf/server.xml \
    && rm -rf /usr/local/tomcat/webapps/*
COPY --from=build /app/target/UniversidadJPA-1.0-SNAPSHOT.war /usr/local/tomcat/webapps/universidad.war

EXPOSE 8080
CMD ["catalina.sh", "run"]
