# Priorización de hallazgos SCA

Este documento prioriza las vulnerabilidades de dependencias de Spring PetClinic según cuatro criterios: CVSS, EPSS, CISA KEV y alcanzabilidad. También registra la decisión tomada con cada una. El análisis parte del SBOM original del fork (Spring Boot 4.1.0, [`evidencia/sbom.cdx.json`](../../evidencia/sbom.cdx.json)) y termina en el estado actual (Spring Boot 4.2.0).

## Fuentes y fecha

| Criterio | Fuente | Versión o fecha |
| --- | --- | --- |
| Vulnerabilidades y CVSS | Grype `v0.121.3`, la misma versión que el job `sca` | Base de datos del 29 de noviembre de 2026 |
| EPSS | Puntuación EPSS de FIRST incluida en la base de Grype | 29 de noviembre de 2026 |
| KEV | Catálogo *Known Exploited Vulnerabilities* de CISA | Versión 2026.11.27, 1808 entradas |
| Alcanzabilidad | Revisión del código (`src/main`) y de la configuración de PetClinic | 29 de noviembre de 2026 |

## Método

**Alcanzabilidad.** Una vulnerabilidad es alcanzable si el código vulnerable se ejecuta con la configuración de PetClinic. Para cada componente se comprobó lo siguiente:

- **Sin WebSocket:** no hay endpoints WebSocket ni `@ServerEndpoint`.
- **Sin JSON de entrada:** ningún controlador usa `@RequestBody`. Los formularios se envían como `application/x-www-form-urlencoded`. Jackson solo serializa respuestas, como `/vets` y Actuator.
- **Sin XsltView:** las vistas son Thymeleaf; no se usa `XsltView` ni el renderizado de fragmentos SSE.
- **Tomcat con lo mínimo:** sin HTTP/2, AJP, servlet CGI, rewrite valve, `RedirectValve`, `ExpiresFilter` ni clustering. La prueba `embeddedTomcatRunsWithoutClustering` confirma esto último.
- **Sin autenticación en Tomcat:** no hay DIGEST, FORM, CLIENT_CERT, realms, JASPIC ni restricciones de seguridad.
- **Sin TLS en la aplicación:** TLS se terminaría fuera de la aplicación, en el Ingress.
- **Logback como registro:** Log4j solo está como puente y no se usa `MapMessage`.
- **PostgreSQL condicional:** el controlador solo se usa con el perfil `postgres`, y la vulnerabilidad requiere un atacante en la red interna.

Cuando la descripción pública no permite saber qué parte de Tomcat afecta, la vulnerabilidad se trata como alcanzable. Es un criterio conservador.

**Regla de prioridad.**

| Prioridad | Condición | Plazo de atención |
| --- | --- | --- |
| P1, inmediata | Está en KEV, o tiene CVSS ≥ 9.0 y es alcanzable | Antes de integrar el siguiente PR |
| P2, alta | Es alcanzable y tiene CVSS ≥ 7.0 o EPSS en el percentil ≥ 50 | En la semana |
| P3, media | No es alcanzable y tiene CVSS ≥ 7.0, o es alcanzable con CVSS < 7.0 | Con la siguiente actualización de dependencias |
| P4, baja | No es alcanzable y tiene CVSS < 7.0 | Seguimiento por Dependabot |

**Decisión.**

- **Si hay corrección publicada:** se actualiza, aunque la vulnerabilidad no sea alcanzable. Basta con subir una versión gestionada por Spring Boot, el costo es bajo y se elimina el riesgo de un análisis de alcanzabilidad equivocado. La prioridad decide el orden y la urgencia.
- **Si no hay corrección:** se evalúa la alcanzabilidad. Si no es alcanzable, se documenta con VEX y una prueba que respalde la afirmación.

## Resultado

**SBOM original (Spring Boot 4.1.0).** Grype reportó 60 coincidencias, que corresponden a **55 vulnerabilidades únicas**: varias aparecen dos veces, como CVE y como aviso GHSA.

| Componente | Vulnerabilidades |
| --- | ---: |
| `tomcat-embed-core` 11.0.22 | 37 |
| `jackson-databind` 3.1.4 | 7 |
| `tomcat-embed-websocket` 11.0.22 | 5 |
| `jackson-core` 3.1.4 | 2 |
| `spring-webmvc` 7.0.8 | 2 |
| `postgresql` 42.7.11 | 1 |
| `log4j-api` 2.25.4 | 1 |

Por CVSS hay 16 críticas (≥ 9.0), 27 altas, 10 medias y 2 bajas o sin puntuación. **Ninguna está en el catálogo KEV.** El EPSS más alto es 0.86 % (percentil 56): la probabilidad de explotación en los próximos 30 días es baja para todas.

**Aplicando alcanzabilidad, la prioridad cambia mucho.** De las 16 críticas por CVSS, solo una queda como P1 (CVE-2026-65637, procesamiento HTTP de Tomcat). Las demás afectan a funciones que PetClinic no usa.

| Prioridad | Vulnerabilidades |
| --- | ---: |
| P1 | 1 |
| P2 | 4 |
| P3 | 40 |
| P4 | 10 |

**Cómo se resolvieron.**

| Resolución | Vulnerabilidades | Incluye |
| --- | ---: | --- |
| [PR #3](https://github.com/f-magdiel/spring-petclinic/pull/3): Spring Boot 4.1.0 → 4.1.2 (Tomcat 11.0.27, Spring MVC 7.0.10, Jackson 3.1.7, PostgreSQL JDBC 42.7.14, Log4j 2.25.5) | 45 | La P1 y tres P2 |
| [PR #16](https://github.com/f-magdiel/spring-petclinic/pull/16): Tomcat 11.0.27 → 11.0.29 | 9 | Una P2 (CVE-2026-117517) |
| [VEX](vex/petclinic-tomcat.openvex.json): CVE-2026-133325 | 1 | P3: CVSS 9.8, pero no alcanzable |

**Estado actual (29 de noviembre de 2026, Spring Boot 4.2.0).** Grype no reporta vulnerabilidades abiertas. Solo queda CVE-2026-133325 en Tomcat 11.0.29, suprimida por el VEX. Afecta al clustering con TLS 1.3 y TLS-PSK, que PetClinic no usa, y su corrección (11.0.30) aún no se ha publicado. Tomcat sigue fijado en 11.0.29 porque Spring Boot 4.2.0 gestiona la 11.0.27, que es anterior.

## Caso VEX: CVE-2026-133325

| Criterio | Valor |
| --- | --- |
| Componente | `tomcat-embed-core` 11.0.29 |
| CVSS | 9.8 (crítica) |
| EPSS | 0.58 % (percentil 42) |
| KEV | No |
| Corrección | Tomcat 11.0.30, pendiente de publicación |
| Alcanzable | No: solo afecta a nodos de un clúster de Tomcat con TLS 1.3 y TLS-PSK, y PetClinic arranca sin clustering |
| Prueba | `PetClinicIntegrationTests#embeddedTomcatRunsWithoutClustering`, que se ejecuta en el job `sca` antes de aplicar el VEX |
| Declaración | `not_affected`, justificación `vulnerable_code_not_in_execute_path` |
| Revisión | Retirar el VEX y actualizar cuando se publique Tomcat 11.0.30 |

## Cómo reproducirlo

```bash
# Vulnerabilidades del SBOM original (Spring Boot 4.1.0)
docker run --rm -v "$PWD/evidencia:/w:ro" anchore/grype:v0.121.3 \
  sbom:/w/sbom.cdx.json -o json > grype-4.1.0.json

# Estado actual, con el VEX aplicado
./mvnw -DskipTests package
docker run --rm -v "$PWD:/w:ro" anchore/syft:v1.42.3 \
  scan file:/w/target/spring-petclinic-4.0.0-SNAPSHOT.jar -o cyclonedx-json > sbom-actual.cdx.json
docker run --rm -v "$PWD:/w:ro" anchore/grype:v0.121.3 \
  sbom:/w/sbom-actual.cdx.json --vex /w/security/sbom/vex/petclinic-tomcat.openvex.json --show-suppressed

# Catálogo KEV de CISA
curl -s https://www.cisa.gov/sites/default/files/feeds/known_exploited_vulnerabilities.json -o kev.json
```

## Limitaciones

- La alcanzabilidad se evaluó revisando la configuración y el código, no con análisis de flujo de llamadas. Por eso las vulnerabilidades sin detalle público se tratan como alcanzables.
- EPSS y KEV cambian a diario. Esta priorización es válida a la fecha indicada y se repite con cada actualización de dependencias.
- Este análisis cubre las bibliotecas del JAR. Los paquetes del sistema operativo de la imagen de contenedor se analizan con Trivy en el job `iac`.

## Tabla completa

Ordenada por prioridad, CVSS y percentil EPSS. "Corregida en" es la primera versión de la misma rama que corrige la vulnerabilidad.

| Prioridad | Vulnerabilidad | Componente | CVSS | EPSS (percentil) | KEV | Alcanzable | Motivo | Corregida en | Resolución |
|---|---|---|---:|---|---|---|---|---|---|
| P1 | CVE-2026-65637 | tomcat-embed-core 11.0.22 | 9.8 | 0.77 % (52) | No | Sí | procesamiento HTTP general; detalle no público, se asume alcanzable | 11.0.25 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P2 | CVE-2026-77762 | tomcat-embed-core 11.0.22 | 8.1 | 0.43 % (29) | No | Sí | campos trailer en peticiones HTTP/1.1 chunked | 11.0.26 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P2 | CVE-2026-88041 | tomcat-embed-core 11.0.22 | 7.5 | 0.43 % (29) | No | Sí | campos trailer en peticiones HTTP/1.1 chunked | 11.0.27 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P2 | CVE-2026-78437 | tomcat-embed-core 11.0.22 | 7.3 | 0.33 % (19) | No | Sí | petición malformada en HTTP/1.1 | 11.0.26 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P2 | CVE-2026-117517 | tomcat-embed-core 11.0.22 | 7.3 | 0.3 % (15) | No | Sí | corrección incompleta de otra CVE; se asume alcanzable | 11.0.29 | Corregida en PR #16 (Tomcat 11.0.29) |
| P3 | CVE-2026-65905 | tomcat-embed-core 11.0.22 | 9.8 | 0.76 % (51) | No | No | autenticador DIGEST no configurado | 11.0.25 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-76183 | tomcat-embed-websocket 11.0.22 | 9.8 | 0.69 % (48) | No | No | sin endpoints WebSocket | 11.0.26 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-86248 | tomcat-embed-core 11.0.22 | 9.8 | 0.61 % (43) | No | No | sin autenticación CLIENT_CERT | 11.0.26 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-47884 | spring-webmvc 7.0.8 | 9.8 | 0.6 % (43) | No | No | no usa XsltView ni fragmentos SSE | 7.0.9 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-133325 | tomcat-embed-core 11.0.29 | 9.8 | 0.58 % (42) | No | No | sin clustering (prueba embeddedTomcatRunsWithoutClustering) | 11.0.30 | VEX (11.0.30 sin publicar) |
| P3 | CVE-2026-47890 | spring-webmvc 7.0.8 | 9.8 | 0.56 % (41) | No | No | no usa XsltView ni fragmentos SSE | 7.0.9 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-65182 | tomcat-embed-core 11.0.22 | 9.1 | 0.67 % (47) | No | No | sin restricciones de seguridad (security constraints) | 11.0.25 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-68525 | tomcat-embed-core 11.0.22 | 9.1 | 0.66 % (46) | No | No | sin autenticación FORM de Tomcat | 11.0.25 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-116561 | tomcat-embed-core 11.0.22 | 9.1 | 0.6 % (43) | No | No | sin Jakarta Authentication (JASPIC) | 11.0.29 | Corregida en PR #16 (Tomcat 11.0.29) |
| P3 | CVE-2026-55276 | tomcat-embed-core 11.0.22 | 9.1 | 0.6 % (43) | No | No | sin restricciones de autorización | 11.0.23 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-101296 | tomcat-embed-core 11.0.22 | 9.1 | 0.58 % (42) | No | No | sin realm JNDI | 11.0.27 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-103119 | tomcat-embed-core 11.0.22 | 9.1 | 0.54 % (39) | No | No | la aplicación no usa escritura no bloqueante (servlets síncronos) | 11.0.27 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-118028 | tomcat-embed-core 11.0.22 | 9.1 | 0.53 % (38) | No | No | RedirectValve no configurada | 11.0.29 | Corregida en PR #16 (Tomcat 11.0.29) |
| P3 | CVE-2026-86350 | tomcat-embed-core 11.0.22 | 9.1 | 0.43 % (29) | No | No | HTTP/2 no habilitado | 11.0.26 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-101356 | tomcat-embed-core 11.0.22 | 9.1 | 0.42 % (28) | No | No | HTTP/2 no habilitado | 11.0.27 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-54291 | postgresql 42.7.11 | 8.2 | 0.24 % (9) | No | Condicional | solo con el perfil postgres y un atacante en la red interna | 42.7.12 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-66422 | tomcat-embed-core 11.0.22 | 8.1 | 0.55 % (40) | No | No | sin security-role-ref ni realm | 11.0.25 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-68569 | tomcat-embed-core 11.0.22 | 8.1 | 0.47 % (33) | No | No | Tomcat no autentica usuarios en PetClinic | 11.0.25 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-65183 | tomcat-embed-core 11.0.22 | 8.1 | 0.46 % (32) | No | No | no usa sockets de dominio Unix | 11.0.25 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-68763 | tomcat-embed-core 11.0.22 | 7.5 | 0.86 % (56) | No | No | HTTP/2 no habilitado | 11.0.25 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-89407 | jackson-core 3.1.4 | 7.5 | 0.84 % (55) | No | No | no se lee JSON de entrada: ningún @RequestBody | 3.1.7 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-65927 | tomcat-embed-core 11.0.22 | 7.5 | 0.68 % (48) | No | No | rewrite valve no configurada | 11.0.25 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-68497 | jackson-databind 3.1.4 | 7.5 | 0.64 % (45) | No | No | no se lee JSON de entrada: ningún @RequestBody | 3.1.6 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-89425 | jackson-core 3.1.4 | 7.5 | 0.61 % (44) | No | No | no se lee JSON de entrada: ningún @RequestBody | 3.1.7 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-91776 | jackson-databind 3.1.4 | 7.5 | 0.57 % (41) | No | No | no se lee JSON de entrada: ningún @RequestBody | 3.1.7 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-91777 | jackson-databind 3.1.4 | 7.5 | 0.56 % (41) | No | No | no se lee JSON de entrada: ningún @RequestBody | 3.1.7 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-93446 | tomcat-embed-core 11.0.22 | 7.5 | 0.49 % (35) | No | No | la aplicación no termina TLS | 11.0.27 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-77791 | tomcat-embed-websocket 11.0.22 | 7.5 | 0.49 % (35) | No | No | sin endpoints WebSocket | 11.0.26 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-78383 | tomcat-embed-core 11.0.22 | 7.5 | 0.49 % (35) | No | No | conector AJP deshabilitado | 11.0.26 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-79677 | tomcat-embed-websocket 11.0.22 | 7.5 | 0.49 % (35) | No | No | sin endpoints WebSocket | 11.0.26 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-118233 | tomcat-embed-core 11.0.22 | 7.5 | 0.46 % (32) | No | No | sin protocolos de upgrade (WebSocket o h2c) en uso | 11.0.29 | Corregida en PR #16 (Tomcat 11.0.29) |
| P3 | CVE-2026-118436 | tomcat-embed-core 11.0.22 | 7.5 | 0.46 % (32) | No | No | servlet CGI deshabilitado | 11.0.29 | Corregida en PR #16 (Tomcat 11.0.29) |
| P3 | CVE-2026-116830 | tomcat-embed-core 11.0.22 | 7.5 | 0.46 % (32) | No | No | HTTP/2 no habilitado | 11.0.29 | Corregida en PR #16 (Tomcat 11.0.29) |
| P3 | CVE-2026-116600 | tomcat-embed-websocket 11.0.22 | 7.5 | 0.46 % (32) | No | No | sin endpoints WebSocket | 11.0.29 | Corregida en PR #16 (Tomcat 11.0.29) |
| P3 | CVE-2026-87022 | tomcat-embed-websocket 11.0.22 | 7.5 | 0.38 % (24) | No | No | sin endpoints WebSocket | 11.0.26 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-53404 | tomcat-embed-core 11.0.22 | 7.3 | 0.65 % (46) | No | No | rewrite valve no configurada | 11.0.23 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-75973 | tomcat-embed-core 11.0.22 | 7.3 | 0.4 % (25) | No | No | Tomcat no autentica usuarios en PetClinic | 11.0.26 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-106012 | tomcat-embed-core 11.0.22 | 7.3 | 0.3 % (15) | No | No | sin security-role-ref | 11.0.29 | Corregida en PR #16 (Tomcat 11.0.29) |
| P3 | CVE-2026-74048 | tomcat-embed-core 11.0.22 | 6.5 | 0.39 % (24) | No | Sí | detalle no público; se asume alcanzable | 11.0.27 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P3 | CVE-2026-77756 | tomcat-embed-core 11.0.22 | 3.7 | 0.35 % (21) | No | Sí | cabecera Transfer-Encoding en HTTP/1.x | 11.0.26 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P4 | CVE-2026-73180 | tomcat-embed-core 11.0.22 | 6.8 | 0.43 % (30) | No | No | sin WebSocket ni sesiones autenticadas | 11.0.25 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P4 | CVE-2026-55956 | tomcat-embed-core 11.0.22 | 6.5 | 0.69 % (48) | No | No | sin restricciones de seguridad en el servlet por defecto | 11.0.23 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P4 | CVE-2026-55955 | tomcat-embed-core 11.0.22 | 6.5 | 0.44 % (30) | No | No | sin clustering | 11.0.23 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P4 | CVE-2026-59889 | jackson-databind 3.1.4 | 6.5 | 0.39 % (25) | No | No | no se lee JSON de entrada: ningún @RequestBody | 3.1.5 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P4 | CVE-2026-73581 | tomcat-embed-core 11.0.22 | 6.5 | 0.18 % (4) | No | No | la aplicación no valida certificados de cliente | 11.0.26 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P4 | CVE-2026-49844 | log4j-api 2.25.4 | 6.3 | 0.81 % (54) | No | No | usa Logback; no emplea MapMessage de Log4j | 2.25.5 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P4 | CVE-2026-83557 | jackson-databind 3.1.4 | 5.6 | 0.71 % (49) | No | No | no se lee JSON de entrada: ningún @RequestBody | 3.1.6 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P4 | CVE-2026-19032 | jackson-databind 3.1.4 | 5.3 | 0.57 % (41) | No | No | no se lee JSON de entrada: ningún @RequestBody | 3.1.6 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P4 | CVE-2026-77310 | jackson-databind 3.1.4 | 5.3 | 0.31 % (17) | No | No | no se lee JSON de entrada: ningún @RequestBody | 3.1.5 | Corregida en PR #3 (Spring Boot 4.1.2) |
| P4 | CVE-2026-121649 | tomcat-embed-core 11.0.22 | 0.0 | 0.23 % (8) | No | No | ExpiresFilter no configurado | 11.0.29 | Corregida en PR #16 (Tomcat 11.0.29) |

