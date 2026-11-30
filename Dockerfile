# Imagem de execução da release. Gere o JAR antes de construir a imagem:
# ./mvnw -B --no-transfer-progress -DskipTests package
FROM eclipse-temurin:17-jre-jammy

RUN groupadd --system spring \
	&& useradd --system --gid spring --home-dir /app --shell /usr/sbin/nologin spring \
	&& apt-get update \
	&& apt-get install --no-install-recommends --yes curl \
	&& rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY --chown=spring:spring target/spring-petclinic-*.jar app.jar

USER spring
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
  CMD curl --fail --silent --show-error --max-time 5 http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
