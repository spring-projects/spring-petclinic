# Imagen de ejecución de Spring PetClinic.
#
# Copia el JAR que el job `sca` empaquetó, probó (Tomcat sin clustering) y
# escaneó con Grype, para que el SBOM y el VEX describan el mismo binario
# que se despliega.
#
# Construcción local desde la raíz del repositorio:
#   ./mvnw -DskipTests package
#   docker build -f infra/Dockerfile -t petclinic:local .

# JRE 17 sobre Ubuntu 24.04, fijada por digest del índice multiplataforma
# (linux/amd64 en CI y linux/arm64 en equipos con Apple Silicon).
FROM eclipse-temurin:17-jre-noble@sha256:ad806840ae514b83d3d8e3a00a5c1b7302fb0a6ae02bbbaf8a8bf1ffdf5367c6

# Usuario de sistema sin shell de inicio ni directorio personal.
RUN groupadd --system --gid 10001 petclinic \
 && useradd --system --uid 10001 --gid petclinic --no-create-home --shell /usr/sbin/nologin petclinic

WORKDIR /app

# El JAR queda como propiedad de root: el proceso puede leerlo, pero no modificarlo.
COPY target/spring-petclinic-*.jar /app/app.jar

USER 10001:10001

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=90s --retries=3 \
  CMD curl --fail --silent --output /dev/null http://127.0.0.1:8080/actuator/health || exit 1

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
