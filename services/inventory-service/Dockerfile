FROM eclipse-temurin:21-jdk-alpine AS builder

RUN apk add --no-cache maven

WORKDIR /build

COPY pom.xml ./pom.xml
COPY shared/ecom-events/pom.xml ./shared/ecom-events/pom.xml
COPY services/catalog-service/pom.xml ./services/catalog-service/pom.xml
COPY services/order-service/pom.xml ./services/order-service/pom.xml
COPY services/inventory-service/pom.xml ./services/inventory-service/pom.xml
COPY services/payment-service/pom.xml ./services/payment-service/pom.xml

RUN mvn dependency:go-offline -pl services/inventory-service -am -B -q

COPY shared/ecom-events/src ./shared/ecom-events/src
COPY services/inventory-service/src ./services/inventory-service/src

RUN mvn package -pl services/inventory-service -am -DskipTests -B -q

FROM eclipse-temurin:21-jre-alpine AS runtime

LABEL maintainer="Gabriel Dantas"
LABEL service="inventory-service"
LABEL version="1.0.0"

RUN addgroup -S appgroup && adduser -S appuser -G appgroup

WORKDIR /app

COPY --from=builder /build/services/inventory-service/target/*.jar app.jar

RUN chown appuser:appgroup app.jar

USER appuser

ENV JAVA_OPTS="-XX:+UseContainerSupport \
               -XX:MaxRAMPercentage=75.0 \
               -Djava.security.egd=file:/dev/./urandom"

EXPOSE 8083

HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
  CMD wget -q --spider http://localhost:8083/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]