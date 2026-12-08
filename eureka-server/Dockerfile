FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY common-lib/pom.xml common-lib/pom.xml
COPY eureka-server/pom.xml eureka-server/pom.xml
COPY ms-auth/pom.xml ms-auth/pom.xml
COPY ms-catalogo/pom.xml ms-catalogo/pom.xml
COPY ms-ventas/pom.xml ms-ventas/pom.xml
COPY api-gateway/pom.xml api-gateway/pom.xml
COPY eureka-server/src eureka-server/src
RUN mvn -B -q -pl eureka-server -am package -Dmaven.test.skip=true

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/eureka-server/target/eureka-server-0.0.1-SNAPSHOT.jar app.jar
ENV JAVA_OPTS="-Xms96m -Xmx256m"
EXPOSE 8761
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
