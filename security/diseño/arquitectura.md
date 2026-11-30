# Arquitectura de Spring PetClinic

Aplicación web monolítica en Spring Boot 4.2.0 y Java 17. Genera HTML en el servidor con Thymeleaf y persiste con Spring Data JPA. **No incluye Spring Security**: no hay autenticación, autorización, ni protección CSRF integrada.

## Componentes

![Diagrama de componentes de PetClinic](img/arquitectura-componentes.png)

Fuente editable: [`arquitectura.drawio`](img/arquitectura.drawio), página "Componentes".

**Servicios externos:** ninguno. La aplicación no llama a APIs de terceros. Sus únicas dependencias de ejecución son la base de datos y, en k8s, el Secret con las credenciales.

## Perfiles de base de datos

| Perfil | Base de datos | Dónde se configura | Credenciales |
|---|---|---|---|
| (por defecto) | H2 en memoria | `application.properties` | No aplican |
| `mysql` | MySQL | `application-mysql.properties` | Variables `MYSQL_USER` y `MYSQL_PASS` (valor por defecto `petclinic`) |
| `postgres` | PostgreSQL | `application-postgres.properties` | Variables `POSTGRES_USER` y `POSTGRES_PASS` (valor por defecto `petclinic`) |

El esquema y los datos de ejemplo se cargan al arrancar (`spring.sql.init.mode=always`).

## Despliegue

![Diagrama de despliegue de PetClinic](img/arquitectura-despliegue.png)

Fuente editable: [`arquitectura.drawio`](img/arquitectura.drawio), página "Despliegue". Versión 2 del 29 de noviembre de 2026.

La aplicación se ejecuta en tres entornos:

- **CI (GitHub Actions):** `secretos`, `sast` y `sca` corren en paralelo. Después, `build` construye la imagen `petclinic:ci` con [`infra/Dockerfile`](../../infra/Dockerfile) a partir del mismo JAR que se escaneó, y `dast` la levanta en una red de Docker aislada y ejecuta ZAP baseline. Los reportes se publican en Code scanning y como artefactos. La rama `main` exige un PR con una aprobación y esos checks en verde.
- **Local:** `docker-compose.yml` levanta MySQL o PostgreSQL para desarrollo. La misma imagen (`petclinic:local`) sirve para el ZAP full scan contra la instancia propia.
- **Kubernetes:** los manifiestos de `k8s/` despliegan la aplicación, PostgreSQL y el Secret con las credenciales. El Deployment todavía usa la imagen externa `dsyer/petclinic`; cambiarla por la de `infra/Dockerfile` es una tarea pendiente de IaC.

## Imagen de contenedor

| Aspecto | Valor |
|---|---|
| Archivo | [`infra/Dockerfile`](../../infra/Dockerfile) |
| Imagen base | `eclipse-temurin:17-jre-noble`, fijada por digest del índice multiplataforma (amd64 y arm64) |
| Usuario | `10001`, sin shell de inicio; el job `build` falla si la imagen corre como root |
| Contenido | Solo el JAR que empaquetó, probó y escaneó el job `sca`; es propiedad de root y el proceso no puede modificarlo |
| Salud | `HEALTHCHECK` contra `/actuator/health` |

## Observaciones de seguridad

Observaciones tomadas del código y de los manifiestos, con su estado al 29 de noviembre de 2026:

| # | Observación | Archivo | Estado |
|---|---|---|---|
| 1 | El tráfico entre navegador y aplicación es HTTP sin TLS. | `k8s/petclinic.yml` (Service NodePort sin Ingress) | Abierta (T8) |
| 2 | La aplicación no autentica ni autoriza a nadie. Cualquier visitante puede crear, ver y editar dueños, mascotas y visitas. | `pom.xml` (sin `spring-boot-starter-security`) | Abierta (T1, T4, T14) |
| 3 | `docker-compose.yml` publica los puertos de las bases de datos y MySQL permite `root` sin contraseña. | `docker-compose.yml` | Abierta (T11) |
| 4 | El Secret de PostgreSQL en k8s guarda la contraseña en claro dentro del manifiesto. | `k8s/db.yml` | Abierta (T11) |
| 5 | Los Deployments no definen `securityContext`, límites de recursos ni usuario no root. | `k8s/petclinic.yml`, `k8s/db.yml` | Parcial: la imagen propia corre sin root, pero faltan los manifiestos (T13) |
| 6 | Actuator expone solo `health` e `info`. | `application.properties` | Correcta: verificada por Semgrep y por el ZAP full scan (T10) |
| 7 | No había Dockerfile en el repositorio y k8s usa una imagen externa. | `infra/Dockerfile`, `k8s/petclinic.yml` | Parcial: existe `infra/Dockerfile` endurecido; falta usarlo en k8s |
| 8 | Las páginas no envían cabeceras de seguridad (CSP, anti-clickjacking, X-Content-Type-Options). | Respuestas HTTP | Abierta: detectada por ZAP (reglas 10020, 10021 y 10038) |
