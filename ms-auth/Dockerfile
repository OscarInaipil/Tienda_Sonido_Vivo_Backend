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
COPY ms-auth/src ms-auth/src
RUN mvn -B -q -pl ms-auth -am package -Dmaven.test.skip=true

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/ms-auth/target/ms-auth-0.0.1-SNAPSHOT.jar app.jar
ENV JAVA_OPTS="-Xms96m -Xmx256m"
EXPOSE 8081
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
