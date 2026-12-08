FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY common-lib/pom.xml common-lib/pom.xml
COPY eureka-server/pom.xml eureka-server/pom.xml
COPY ms-auth/pom.xml ms-auth/pom.xml
COPY ms-catalogo/pom.xml ms-catalogo/pom.xml
COPY ms-ventas/pom.xml ms-ventas/pom.xml
COPY api-gateway/pom.xml api-gateway/pom.xml
COPY common-lib/src common-lib/src
COPY ms-catalogo/src ms-catalogo/src
RUN mvn -B -q -pl ms-catalogo -am package -Dmaven.test.skip=true

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/ms-catalogo/target/ms-catalogo-0.0.1-SNAPSHOT.jar app.jar
ENV JAVA_OPTS="-Xms96m -Xmx256m"
EXPOSE 8082
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
