---
title: "Desarrollo seguro de Spring PetClinic"
subtitle: "Documento técnico del proyecto final · Universidad Galileo"
author:
  - Sergio Rolando Oliva del Valle
  - Francisco Magdiel Asicona Mateo
  - Sergio Geovany García Smith
date: "2 de diciembre de 2026"
lang: es-ES
titlepage: true
titlepage-text-color: "1F2937"
titlepage-rule-color: "B85450"
titlepage-rule-height: 2
toc: true
toc-own-page: true
toc-depth: 2
numbersections: true
colorlinks: true
linkcolor: "black"
urlcolor: "blue"
geometry: "margin=2.2cm"
fontsize: 10pt
table-use-row-colors: true
footer-left: "Universidad Galileo · Proyecto final"
header-left: "Desarrollo seguro de Spring PetClinic"
---

# Resumen ejecutivo

**Universidad Galileo · Proyecto final: desarrollo seguro de una aplicación (20 puntos).** Repositorio público: <https://github.com/f-magdiel/spring-petclinic>.

El equipo tomó **Spring PetClinic**, una aplicación web de ejemplo en Spring Boot 4 y Java 17 que no es vulnerable a propósito, y la llevó por el ciclo de desarrollo seguro. Diseño, amenazas, pipeline con guardrails, remediación, plan de pentest y madurez quedaron trazados entre sí y respaldados por evidencia en el repositorio.

**Resultados principales**

- **Diseño:** arquitectura de componentes y de despliegue, DFD con cuatro límites de confianza, clasificación de datos en cuatro niveles y 22 requisitos OWASP ASVS 4.0.3, más 3 de configuración, dependencias y registro.
- **Modelo de amenazas:** 16 amenazas STRIDE en OWASP Threat Dragon, con al menos una por categoría. Cada una tiene mitigación y está trazada a un requisito ASVS y a un control. Hoy hay 9 abiertas y 7 mitigadas.
- **Pipeline en cada PR:** `secretos` (Gitleaks), `sast` (Semgrep, con SARIF), `sca` (Syft, Grype, licencias y VEX), `build` (imagen endurecida, no root) y `dast` (ZAP baseline contra una instancia propia). Cada etapa tiene un umbral documentado y **una evidencia de bloqueo real**. Faltan las etapas de IaC y de publicación en las plataformas de gestión.
- **Guardrails:** permisos mínimos del token, todas las acciones fijadas por SHA y la rama `main` protegida con revisión obligatoria y seis checks requeridos.
- **Dependencias:** las 55 vulnerabilidades del SBOM original se priorizaron con CVSS, EPSS, CISA KEV y alcanzabilidad. Ninguna estaba en KEV y solo una resultó P1. Se resolvieron todas: 54 con actualizaciones y 1 con VEX respaldado por una prueba. Hoy no hay vulnerabilidades abiertas.
- **Remediación:** cuatro correcciones por PR con evidencia antes y después: Actuator expuesto, Spring Boot 4.1.2, Tomcat 11.0.29 y acciones por SHA.
- **Madurez (OWASP SAMM):** de 0.67 a 1.40, con 13 de 15 prácticas en su objetivo.

**Riesgos abiertos de prioridad Alta:** la aplicación no autentica usuarios (T1, T14), no tiene protección CSRF (T4), no usa TLS (T8) y hay credenciales de desarrollo en los manifiestos (T11). El paso siguiente más importante es incorporar Spring Security y endurecer el despliegue en Kubernetes.

**Estado del documento.** Las secciones marcadas como **PENDIENTE (Persona 3)** corresponden a IaC, Dependency-Track, DefectDojo y la quinta remediación. Las completa Persona 3 antes de la entrega.

| Integrante | Rol | Fases |
|:--------------------|:--------------------------------------------------------------|:-----------|
| Sergio Rolando Oliva del Valle | Persona 1: pipeline, secretos, SAST, SCA, licencias, VEX y guardrails | 3, 4 y 7 |
| Francisco Magdiel Asicona Mateo | Persona 2: madurez, diseño, amenazas, priorización, pentest y documento | 0, 1, 2 y 8 |
| Sergio Geovany García Smith | Persona 3: Dependabot, IaC, Dependency-Track, DefectDojo y publicación | 4, 5 y 7 |

# Diagnóstico de madurez inicial

La madurez se evaluó con **OWASP SAMM v2** el 18 de noviembre de 2026, sobre el repositorio, el pipeline y los manifiestos. La escala es 0 (sin práctica), 1 (inicial y ad hoc), 2 (definida y repetible) y 3 (optimizada y medida). Para cada práctica se fijó un objetivo para la entrega final.

| Función | Práctica | Inicial | Objetivo | Situación inicial |
|:----------------|:------------------------------|--------:|---------:|:-------------------------------------------------|
| Gobernanza | Estrategia y métricas (SM) | 0 | 1 | Sin plan de seguridad ni métricas |
| Gobernanza | Políticas y cumplimiento (PC) | 1 | 2 | Política de bloqueo solo para el pipeline; sin requisitos formales |
| Gobernanza | Educación y guía (EG) | 0 | 1 | Sin guías de codificación segura |
| Diseño | Evaluación de amenazas (TA) | 0 | 2 | Sin modelo de amenazas |
| Diseño | Requisitos de seguridad (SR) | 0 | 2 | Solo validaciones de Bean Validation |
| Diseño | Arquitectura de seguridad (SA) | 0 | 1 | Sin autenticación, TLS ni cabeceras por diseño |
| Implementación | Construcción segura (SB) | 2 | 2 | SBOM y gate de Grype ya activos |
| Implementación | Despliegue seguro (SD) | 1 | 2 | Contraseñas en claro y sin `securityContext` en k8s |
| Implementación | Gestión de defectos (DM) | 2 | 2 | Hallazgos en Code scanning y corrección por PR |
| Verificación | Evaluación de arquitectura (AA) | 0 | 1 | Arquitectura sin revisar |
| Verificación | Pruebas basadas en requisitos (RT) | 1 | 2 | Pruebas funcionales, ninguna de seguridad |
| Verificación | Pruebas de seguridad (ST) | 2 | 2 | SAST y SCA en cada PR; faltan DAST e IaC |
| Operaciones | Gestión de incidentes (IM) | 0 | 1 | Sin plan de respuesta ni contacto de seguridad |
| Operaciones | Gestión del entorno (EM) | 1 | 2 | SBOM como inventario; Dependabot sin configurar |
| Operaciones | Gestión operativa (OM) | 0 | 0 | Fuera del alcance académico |

**Promedio inicial: 0.67. Objetivo: 1.53.** La mayor brecha estaba en Diseño (0.0): no había modelo de amenazas, requisitos ni límites de confianza documentados. Detalle en `security/madurez.md`.

# Diseño de la aplicación

## Arquitectura de componentes

PetClinic es un monolito Spring Boot (puerto 8080) que genera HTML en el servidor con Thymeleaf y persiste con Spring Data JPA. **No incluye Spring Security**: no hay autenticación, autorización ni protección CSRF. No llama a servicios externos. Sus únicas dependencias de ejecución son la base de datos (H2 por defecto, MySQL o PostgreSQL según el perfil) y, en Kubernetes, el Secret con las credenciales.

![Arquitectura de componentes y límites de confianza](../security/diseño/img/arquitectura-componentes.png){width=100%}

## Despliegue

La aplicación se ejecuta en tres entornos:

- **CI:** GitHub Actions construye la imagen con `infra/Dockerfile` y la prueba con ZAP en una red de Docker aislada.
- **Local:** `docker-compose.yml` levanta las bases de datos, y la misma imagen sirve para el ZAP full scan.
- **Kubernetes:** los manifiestos de `k8s/` despliegan la aplicación, PostgreSQL y el Secret.

![Diagrama de despliegue, versión 2 del 29 de noviembre de 2026](../security/diseño/img/arquitectura-despliegue.png){width=100%}

**Imagen de contenedor (`infra/Dockerfile`):**

- Base `eclipse-temurin:17-jre-noble`, fijada por digest del índice multiplataforma (amd64 y arm64).
- Usuario de sistema `10001`, sin shell de inicio.
- Contiene solo el JAR que el pipeline escaneó y probó; es propiedad de root y el proceso no puede modificarlo.
- `HEALTHCHECK` contra `/actuator/health`.

El Deployment de Kubernetes todavía usa la imagen externa `dsyer/petclinic`; cambiarla es una tarea pendiente de IaC.

## Diagrama de flujo de datos

![DFD en OWASP Threat Dragon; en rojo, los elementos con amenazas abiertas](../security/diseño/img/dfd.png){width=100%}

| Límite | Qué separa | Controles actuales | Controles que faltan |
|:------|:-----------------------|:------------------------------------------|:------------------------------------|
| TB1 → TB2 | Cliente no confiable y aplicación | Bean Validation, `setDisallowedFields("id", "*.id")` y validación de paginación | Autenticación, autorización, TLS, CSRF, cabeceras de seguridad y límite de tasa |
| TB2 → TB3 | Aplicación y base de datos | Consultas parametrizadas de JPA y usuario `petclinic` distinto de root | TLS en JDBC, mínimo privilegio y secretos fuera del repositorio |
| TB4 | Código fuente y CI | Permisos mínimos, acciones por SHA, Gitleaks, Semgrep, Grype con VEX, imagen no root, ZAP y protección de `main` | Commits firmados y escaneo de IaC |

Los flujos principales son:

- **F1 y F2:** HTTP entre el navegador y los controladores. Llevan nombre, dirección y teléfono de los dueños, sin TLS.
- **F3:** consulta a Actuator.
- **F5 y F6:** JDBC hacia la base de datos.
- **F8 a F10:** código, SBOM, imagen y reportes entre GitHub y el pipeline.

Detalle en `security/diseño/dfd.md`.

## Clasificación de datos

| Nivel | Definición | Datos de PetClinic | En tránsito hoy |
|:----------|:------------------------------|:-------------------------------------------|:--------------------|
| Restringido | Secretos que dan acceso a otros sistemas | Credenciales de la base de datos (`MYSQL_PASS`, `POSTGRES_PASS`) | Variables de entorno; Secret de k8s en claro |
| Confidencial | Datos que identifican a una persona | Nombre, dirección y teléfono del dueño; relación mascota-dueño; descripción de la visita | HTTP y JDBC sin cifrar |
| Interno | Información operativa sin datos personales directos | Nombre y fecha de nacimiento de la mascota; fecha de la visita | HTTP sin cifrar |
| Público | Se puede mostrar a cualquiera | Veterinarios, especialidades y tipos de mascota | HTTP |

PetClinic **no maneja pagos ni credenciales de usuario**, porque no tiene inicio de sesión. Los datos Confidenciales viajan sin TLS y sin autenticación previa, y la descripción de la visita es texto libre que se muestra en HTML.

## Requisitos de seguridad (OWASP ASVS 4.0.3)

Se definieron 22 requisitos de nivel 1 y 2 aplicados a PetClinic, cada uno con una verificación concreta y el control que lo comprueba, más 3 requisitos de configuración, dependencias y registro aportados por Persona 3. Estado al 29 de noviembre: **9 cumplen, 5 parciales, 7 no cumplen y 1 pendiente de verificar.**

| # | ASVS | Requisito | Estado | Control |
|--:|:-----------|:---------------------------------------------------------|:---------|:----------------------|
| 1 | V5.1.3 | Validación positiva de toda entrada del usuario | Parcial | Pruebas unitarias |
| 2 | V5.3.4 | Consultas parametrizadas, sin concatenar SQL | Cumple | ZAP full scan |
| 3 | V5.3.3 | Codificación de salida HTML contra XSS | Cumple | ZAP (DAST) |
| 4 | V5.1.2 | Protección contra asignación masiva (`id`) | Cumple | Pruebas unitarias |
| 5 | V4.1.1 | Control de acceso en el servidor | No cumple | Revisión y pentest |
| 6 | V4.2.2 | Protección CSRF en formularios | No cumple | ZAP (DAST) |
| 7 | V9.1.1 | TLS en todo el tráfico del cliente | No cumple | IaC (pendiente) |
| 8 | V14.4.3-5 | Cabeceras CSP, X-Content-Type-Options y HSTS | No cumple | ZAP baseline |
| 9 | V7.4.1 | Errores genéricos sin trazas | Cumple | ZAP (DAST) |
| 10 | V14.3.2 | Sin endpoints de administración expuestos | Cumple | Semgrep (regla propia) |
| 11 | V2.10.4 | Ningún secreto en el repositorio | Parcial | Gitleaks |
| 12 | V14.2.1 | Dependencias sin vulnerabilidades corregibles | Cumple | Grype (job `sca`) |
| 13 | V14.2.5 | Inventario de componentes (SBOM) | Cumple | Syft (job `sca`) |
| 14 | V14.1.1 | Pipeline de construcción seguro | Cumple | Revisión de workflows |
| 15 | V7.1.1 | Registros sin datos personales | Pendiente | Revisión manual |
| 16 | V1.1.2 | Modelo de amenazas actualizado | Cumple | Revisión de PR |
| 17 | V5.1.4 | Validación de rangos en rutas y paginación | Parcial | Pruebas y ZAP |
| 18 | V8.3.4 | Datos personales protegidos según su nivel | Parcial | Revisión de diseño |
| 19 | V2.1.1 | Autenticación con contraseñas robustas | No cumple | Revisión y pentest |
| 20 | V3.4.1-3 | Cookie de sesión con Secure, HttpOnly y SameSite | Parcial | ZAP baseline |
| 21 | V7.2.2 | Auditoría de decisiones de acceso | No cumple | Revisión manual |
| 22 | V11.1.4 | Límite contra abuso automatizado | No cumple | Pentest (PT-07) |

Los 7 requisitos que no cumplen (autenticación, acceso, CSRF, TLS, cabeceras, auditoría y control de abuso) explican las amenazas abiertas de la sección siguiente. Detalle en `security/diseño/requisitos-asvs.md`.

# Modelo de amenazas y matriz de trazabilidad

## Método

Se aplicó **STRIDE sobre el DFD en OWASP Threat Dragon**. El modelo está en `security/threat-model/modelo-threat-dragon.json`. Impacto y probabilidad se califican de 1 a 3, y la prioridad es su producto: **Alta** si es 6 o más, **Media** si está entre 3 y 5, y **Baja** si es 2 o menos.

## Amenazas

| T | STRIDE | Componente | Amenaza | Prioridad | Estado |
|:----|:-------|:----------------|:-----------------------------------------------------|:---------|:---------|
| T1 | S | P1 Controladores | Cualquier visitante actúa como personal de la clínica (sin autenticación) | Alta | Abierta |
| T2 | S | F2 HTML | Robo de sesión por cookie sin Secure ni SameSite | Media | Abierta |
| T3 | T | F1b HTTP | Asignación masiva del campo `id` en formularios | Media | Mitigada |
| T4 | T | F1 HTTP | CSRF en los formularios POST | Alta | Abierta |
| T5 | T | F5 SQL | Inyección SQL en la búsqueda | Media | Mitigada |
| T6 | R | D1 Base de datos | Cambios en datos personales sin registro del autor | Media | Abierta |
| T7 | R | D3 Repositorio Git | Cambios en el código sin revisión | Media | Mitigada |
| T8 | I | F1 HTTP | Datos personales en tránsito sin TLS | Alta | Abierta |
| T9 | I | P1 Controladores | Mensajes de error con detalles internos | Baja | Mitigada |
| T10 | I | P3 Actuator | Exposición de endpoints de administración | Media | Mitigada |
| T11 | I | D1 Base de datos | Credenciales de la base en claro en el repositorio | Alta | Abierta |
| T12 | D | F1 HTTP | Peticiones abusivas sin límite de tasa | Media | Abierta |
| T13 | D | P1 Controladores | Contenedor sin límites de recursos ni `securityContext` | Media | Abierta |
| T14 | E | P1 Controladores | Acceso a cualquier registro cambiando el identificador (IDOR) | Alta | Abierta |
| T15 | E | P2 Persistencia | Explotación de una dependencia vulnerable | Alta | Mitigada |
| T16 | E | P4 Pipeline | Acción de terceros comprometida en el pipeline | Media | Mitigada |

Hay amenazas en las seis categorías: S (T1, T2), T (T3 a T5), R (T6, T7), I (T8 a T11), D (T12, T13) y E (T14 a T16). Cada amenaza tiene su mitigación detallada en `security/threat-model/amenazas.md`.

## Matriz de trazabilidad

| T | Requisito ASVS | Control que la verifica | Estado del control |
|:--|:-----------|:-------------------------------------------------------------|:-----------------|
| T1 | #19, #5 | Revisión del diseño; casos WSTG-ATHN del pentest | Manual y planificado |
| T2 | #20, #7 | ZAP baseline (reglas 10011, 10054 y 3); Checkov sobre k8s | Activo; IaC pendiente |
| T3 | #4 | Pruebas de los controladores; regla Semgrep para `@InitBinder` | Activo; regla pendiente |
| T4 | #6 | ZAP baseline (10202) y full scan (20012) | Activo |
| T5 | #2 | ZAP full scan: reglas de inyección SQL sin hallazgos | Ejecutado |
| T6 | #21, #15, #19 | Revisión del diseño | Manual |
| T7 | #14 | Protección de `main` con revisión y checks obligatorios | Activo |
| T8 | #7, #8, #18 | ZAP baseline (10035, HSTS); Checkov sobre el Ingress | Activo; IaC pendiente |
| T9 | #9 | ZAP baseline y full scan (10023, 90022) | Activo |
| T10 | #10 | Regla propia de Semgrep (bloquea); ZAP 40042 | Activo |
| T11 | #11 | Gitleaks (bloquea credenciales nuevas); Checkov | Activo; IaC pendiente |
| T12 | #22, #17 | Pentest PT-07 (WSTG-BUSL-05); límite de tasa en el Ingress | Planificado; IaC pendiente |
| T13 | #14, #22 | Job `build` (falla si corre como root); Checkov sobre k8s | Activo; k8s pendiente |
| T14 | #5, #19 | Revisión del diseño; pentest PT-01 (WSTG-ATHZ-04) | Manual y planificado |
| T15 | #12, #13 | Job `sca` (Syft, Grype y VEX); Dependabot; priorización | Activo |
| T16 | #14 | Permisos mínimos y acciones por SHA; Dependabot; protección de `main` | Activo |

# Pipeline DevSecOps

## Arquitectura

El workflow `.github/workflows/devsecops.yml` se ejecuta en cada pull request hacia `develop` y `main`.

![Corrida del pipeline: secretos, sast y sca en paralelo; build y después dast](../evidencia/25-dast-pipeline-verde.png){width=100%}

| Job | Herramienta | Depende de | Qué publica |
|:--------|:----------------------------|:---------------|:--------------------------------------------|
| `secretos` | Gitleaks (historial completo) | — | Artefacto `gitleaks-report` |
| `sast` | Semgrep con reglas propias | — | SARIF en Code scanning |
| `sca` | Syft, Grype, VEX y reporte de licencias | — | `sbom.cdx.json`, `license-report`, `petclinic-jar` y SARIF |
| `build` | Docker con `infra/Dockerfile` | `secretos`, `sast` y `sca` | Artefacto `petclinic-image` |
| `dast` | ZAP baseline con `.zap/rules.tsv` | `build` | Artefacto `zap-baseline` y resumen |
| `iac` | Checkov y Trivy | `build` | **PENDIENTE (Persona 3)** |
| Publicación | Dependency-Track y DefectDojo | Todos | **PENDIENTE (Persona 3)** |

## Herramientas y justificación

| Etapa | Herramienta | Por qué se eligió |
|:-------------|:-------------|:------------------------------------------------------------------|
| Secretos | Gitleaks | Revisa todo el historial de Git, no solo el último commit, y permite exceptuar credenciales de desarrollo conocidas con `.gitleaks.toml`. Corre en un contenedor fijado por digest. |
| SAST | Semgrep | Permite escribir reglas propias para riesgos concretos de PetClinic, como la exposición de Actuator, y genera SARIF para Code scanning. Se usa también en VS Code. |
| SCA | Syft y Grype | Syft genera el SBOM CycloneDX del JAR real; Grype lo escanea con umbral, EPSS y soporte de VEX (OpenVEX). Las dos son de Anchore y comparten formato. |
| Build | Docker | La imagen se construye con el mismo JAR que se escaneó, así que el SBOM y el VEX describen el binario desplegado. |
| DAST | OWASP ZAP | Baseline pasivo en cada PR, con reglas versionadas en `.zap/rules.tsv`, y full scan activo en local. Es la herramienta de referencia del curso. |
| Dependencias | Dependabot | Integrado en GitHub; vigila Maven, Gradle, Actions y las imágenes base, con alertas de seguridad. |

## Política de bloqueo

Ningún control de bloqueo usa `|| true` ni `continue-on-error`: el código de salida de cada herramienta decide el resultado del job. Detalle y excepciones en `security/politica-de-bloqueo.md`.

| Check | Bloquea | Solo avisa | Justificación |
|:-----------|:-------------------------------------|:---------------------------|:----------------------------------|
| `secretos` | Cualquier secreto en el historial | — | Un secreto en un repositorio público es explotable de inmediato |
| `sast` | Reglas propias de severidad `ERROR` | Reglas del registro (IDE y local) | Las reglas genéricas dan falsos positivos, como la regla CSRF de Django sobre Thymeleaf |
| `sca` | `High` o `Critical` con corrección disponible | Severidades menores y vulnerabilidades sin corrección | Lo que no tiene corrección se prioriza y se trata con VEX |
| Licencias | — | Todo (`needs_review`) | PetClinic es Apache 2.0 y no se distribuye como producto |
| `build` | Imagen que no se construye o corre como root | — | Una imagen root anula el endurecimiento |
| `dast` | Reglas `FAIL` de `.zap/rules.tsv`, o la aplicación no arranca | Reglas `WARN` (ZAP con `-I`) | `FAIL` detecta regresiones graves; los hallazgos conocidos quedan en `WARN` con su amenaza |

## Guardrails

- **Permisos mínimos:** `permissions: contents: read` por defecto. Solo `sast` y `sca` reciben `security-events: write` para publicar SARIF.
- **Versiones fijas:** todas las acciones de terceros de los cuatro workflows están **fijadas por SHA completo**, con la versión en un comentario. Dependabot las actualiza. Las imágenes de Gitleaks, ZAP y la base del Dockerfile están fijadas por digest.
- **Protección de `main`:** solo por pull request, con 1 aprobación y la rama al día. Checks obligatorios: `secretos`, `sast`, `sca`, `build`, `dast` y `build (17)` de Maven y Gradle. Force push y borrado bloqueados.

![Checks obligatorios en la protección de main](../evidencia/21b-proteccion-main-checks.png){width=85%}

![PR #39 con los checks en verde, pero bloqueado hasta recibir una aprobación](../evidencia/32-proteccion-main-revision-requerida.png){width=85%}

## Evidencia de bloqueo por etapa

| Etapa | Prueba | Resultado |
|:--------|:------------------------------------------------------------|:------------------------------|
| Gitleaks | Commit temporal con una clave de API falsa (corrida #76) | `leaks found: 1`; `build` y `dast` no se ejecutaron |
| Semgrep | `management.endpoints.web.exposure.include=*` (PR #1) | 1 hallazgo bloqueante, código de salida 1 |
| Grype | Tomcat 11.0.27 con CVE corregidos en 11.0.29 (PR #16) | Código de salida 2 |
| ZAP | Regla 10021 cambiada a `FAIL` en un commit temporal (PR #35) | `FAIL-NEW: 1`, código de salida 1 |

![Gitleaks bloquea el PR: build y dast no se ejecutan](../evidencia/29-secretos-gate-bloqueo.png){width=85%}

![ZAP baseline bloquea con la regla 10021 en FAIL](../evidencia/27-dast-gate-bloqueo.png){width=85%}

# Resultados por herramienta y priorización

## SAST: cinco hallazgos más relevantes

| Hallazgo | Clasificación | Causa y decisión |
|:--------------------------------|:-------------|:-------------------------------------------------------------|
| Exposición total de Actuator | Verdadero positivo, corregido | `include=*` exponía todos los endpoints. El PR #2 limitó la lista a `health,info`. |
| Acciones de GitHub con etiquetas mutables | Verdadero positivo, corregido | `actions/checkout@v2` y `helm/kind-action@v1` podían cambiar de commit. El PR #16 las fijó por SHA. |
| Falta de `allowPrivilegeEscalation: false` en k8s | Verdadero positivo de configuración | `k8s/petclinic.yml` no define `securityContext`. Asignado a IaC (Persona 3). |
| `sudo` en `.devcontainer/Dockerfile` | Verdadero positivo de la regla | Solo afecta al entorno de desarrollo; la imagen de ejecución es `infra/Dockerfile`, sin `sudo`. |
| CSRF de Django en una plantilla Thymeleaf | Falso positivo | La regla espera la sintaxis de Django. La falta real de CSRF se trata con ZAP (T4). |

![Semgrep bloquea la exposición de Actuator](../evidencia/01-sast-actuator-antes.png){width=80%}

## SCA y priorización

Se analizó el SBOM original (Spring Boot 4.1.0) con Grype 0.121.3, EPSS, el catálogo KEV de CISA (versión 2026.11.27, 1808 entradas) y alcanzabilidad. La alcanzabilidad se evaluó revisando el código y la configuración. PetClinic no usa WebSocket, HTTP/2, `XsltView`, JSON de entrada (ningún `@RequestBody`), clustering ni la autenticación de Tomcat.

**Regla de prioridad:**

- **P1:** está en KEV, o tiene CVSS ≥ 9.0 y es alcanzable.
- **P2:** es alcanzable y tiene CVSS ≥ 7.0 o EPSS en el percentil ≥ 50.
- **P3:** no es alcanzable y tiene CVSS ≥ 7.0, o es alcanzable con CVSS < 7.0.
- **P4:** el resto.

| Medida | Resultado |
|:------------------------------------|:-----------------------------------------------------|
| Vulnerabilidades únicas | 55: 37 de `tomcat-embed-core`, 7 de `jackson-databind`, 5 de `tomcat-embed-websocket` y 6 de otros componentes |
| Por CVSS | 16 críticas, 27 altas, 10 medias y 2 bajas o sin puntuación |
| En el catálogo KEV | Ninguna |
| EPSS máximo | 0.86 % (percentil 56) |
| Por prioridad | 1 P1, 4 P2, 40 P3 y 10 P4 |
| Resolución | 45 en el PR #3 (Spring Boot 4.1.2), 9 en el PR #16 (Tomcat 11.0.29) y 1 con VEX |
| Estado actual (Spring Boot 4.2.0) | Sin vulnerabilidades abiertas |

**Conclusión:** de 16 vulnerabilidades críticas por CVSS, solo una es P1 al considerar alcanzabilidad (CVE-2026-65637, procesamiento HTTP de Tomcat). Aun así, todas las que tenían corrección se actualizaron, porque bastaba con subir una versión gestionada y eso elimina el riesgo de un análisis de alcanzabilidad equivocado.

**Caso VEX:**

| Campo | Valor |
|:---|:---|
| Vulnerabilidad | CVE-2026-133325 en Tomcat 11.0.29 (CVSS 9.8, EPSS 0.58 %, no está en KEV) |
| Riesgo | Afecta al clustering de Tomcat con TLS 1.3 y TLS-PSK |
| Corrección | Tomcat 11.0.30, todavía sin publicar |
| Declaración | `not_affected`, justificación `vulnerable_code_not_in_execute_path` |
| Respaldo | Antes de aplicar el VEX, `sca` ejecuta la prueba `embeddedTomcatRunsWithoutClustering` |
| Revisión | Se retira cuando se publique Tomcat 11.0.30 |

**Licencias:** el job `sca` publica `license-report.json` con los metadatos de licencia de las bibliotecas del SBOM. Las bibliotecas sin metadatos quedan en `needs_review` para revisarlas a mano.

## DAST

**ZAP baseline en cada PR.** Se ejecuta contra la imagen del job `build`. Resultado: 0 alertas High, 3 Medium, 7 Low y 3 informativas, sin reglas `FAIL`.

**ZAP full scan en local**, con escaneo activo y contra la instancia propia. Resultado: 0 High, 5 Medium, 7 Low y 4 informativas. Pasaron 133 reglas, entre ellas las de inyección SQL, XSS reflejado, persistente y DOM, path traversal, SSRF, Log4Shell y Spring4Shell. El API scan no aplica, porque PetClinic no expone OpenAPI.

![Resumen del ZAP full scan](../evidencia/31-dast-full-scan-resumen.png){width=80%}

| Hallazgo | Riesgo | Clasificación | Análisis |
|:----------------------------|:------|:------------|:---------------------------------------------------------|
| Falta de token anti-CSRF (10202, 20012) | Medium | Verdadero positivo | Los formularios POST no llevan token y el servidor acepta el envío (T4). Requiere Spring Security. |
| CSP no configurada (10038) | Medium | Verdadero positivo | Sin una segunda barrera contra XSS. Riesgo bajo: Thymeleaf escapa la salida y no se encontró XSS. |
| Sin protección contra clickjacking (10020) | Medium | Verdadero positivo | Las páginas pueden cargarse en un iframe ajeno. Se corrige con `frame-ancestors 'none'`. |
| Fuga de información de Actuator (40042) | Medium | Falso positivo en cuanto al riesgo | Solo responden `health` (`UP`) e `info`; `env`, `heapdump` y `beans` dan 404 (T10). |
| Errores en `/oups` (10023, 90022) | Low | Verdadero positivo de bajo impacto | Mensaje genérico sin traza (T9). Conviene retirar la ruta en producción. |

## IaC e imagen de contenedor

La imagen de `infra/Dockerfile` ya se verifica en el pipeline: el job `build` falla si corre como root. En local se comprobó que corre con `uid=10001`, que `/actuator/health` responde `UP` y que el proceso no puede modificar el JAR.

**PENDIENTE (Persona 3):**

- Job `iac` con Checkov sobre `k8s/`, `docker-compose.yml`, `infra/Dockerfile` y los workflows, y Trivy sobre la imagen.
- Reportes antes y después de corregir.
- Publicación del SBOM en Dependency-Track con al menos una política configurada.

# Remediación y gestión de hallazgos

## Correcciones con evidencia

| # | Hallazgo | Herramienta | PR | Antes | Después |
|---:|:-----------------------------|:-----------|:---------|:-----------------------|:-----------------------|
| 1 | Actuator expuesto (`include=*`) | Semgrep | #1 → #2 | `sast` bloqueado (captura 01) | Lista limitada a `health,info` (captura 02) |
| 2 | Tomcat, Spring MVC, Jackson y PostgreSQL JDBC vulnerables | Grype | #3 | `sca` bloqueado con código 2 | Spring Boot 4.1.2; corrida #12 en verde |
| 3 | Tomcat 11.0.27 con CVE corregidos en 11.0.29 | Grype | #16 | 9 CVE bloqueantes (captura 12) | Tomcat 11.0.29 (captura 14) |
| 4 | Acciones con etiquetas mutables | Semgrep | #16 | `@v2` y `@v1` (captura 05) | Fijadas por SHA (captura 15) |
| 5 | **PENDIENTE (Persona 3):** `securityContext` y límites en k8s, o credenciales en `docker-compose.yml` | Checkov | — | — | — |

![Grype bloquea el PR por Tomcat 11.0.27](../evidencia/12-sca-grype-bloqueo-tomcat.png){width=90%}

**Actualización de dependencias (PR #41).** De los 16 PR de Dependabot, 13 se aplicaron juntos después de probarlos con el pipeline completo, y uno se aplicó en parte: de Maven 3.10.2 solo se tomó la distribución, porque los scripts del wrapper rompían NoHttp. **Checkstyle 14** se descartó porque requiere Java 21, y Dependabot ignora ahora sus versiones mayores.

## Excepciones documentadas

| Excepción | Justificación | Revisión |
|:-------------------------------|:------------------------------------------------------|:---------------------------|
| VEX de CVE-2026-133325 | Código no alcanzable, respaldado por una prueba | Tomcat 11.0.30 |
| ZAP `WARN`: cabeceras de seguridad | Riesgo medio o bajo, sin explotación demostrada | Pasan a `FAIL` al corregirlas |
| ZAP `WARN`: CSRF (10202) | Requiere Spring Security (T4) | Pasa a `FAIL` con autenticación |
| ZAP `WARN`: errores de `/oups` | Ruta de demostración, respuesta genérica | Retirar en producción |
| Credenciales `petclinic` en `.gitleaks.toml` | Credenciales de desarrollo conocidas | Corrección con IaC (T11) |

Toda excepción nueva entra por PR con su justificación y la aprobación de otro integrante.

## Gestión centralizada

**PENDIENTE (Persona 3):** DefectDojo con los hallazgos importados, sin duplicados y con estados y excepciones, más la publicación automática desde el pipeline.

Mientras tanto, los hallazgos se gestionan así:

- **Code scanning:** SARIF de Semgrep y Grype.
- **Alertas de Dependabot.**
- **Registro de evidencias:** `evidencia/pipeline-devsecops.md`.

# Plan de pentest

El plan completo está en `pentest-plan.md`. **Se planifica, no se ejecuta.**

- **Alcance:** la instancia propia construida con `infra/Dockerfile` (perfiles H2 y `postgres`), todas las rutas de la aplicación, Actuator, los manifiestos de `k8s/` en un clúster kind local y `docker-compose.yml`.
- **Fuera de alcance:** demos públicas, GitHub, denegación de servicio volumétrica e ingeniería social.
- **Reglas de enfrentamiento:**
  - Autorización escrita y entorno aislado (`localhost` o kind).
  - Como máximo 50 peticiones por segundo en las pruebas de abuso.
  - Herramientas permitidas: ZAP, Burp Community, `curl`, `sqlmap` en nivel 1 y `kubectl`.
  - Un hallazgo crítico se avisa el mismo día.
  - Las evidencias no llevan datos sensibles.
- **Metodología:** OWASP WSTG v4.2 en cinco fases: preparación, reconocimiento, pruebas, validación con CVSS 3.1 y reporte.

| ID | Amenaza | WSTG | Objetivo | Prioridad |
|:-------|:--------------|:-------------------|:-------------------------------------------|:----------|
| PT-01 | T14 IDOR | ATHZ-04 | Ver y editar dueños ajenos cambiando el identificador | Alta |
| PT-02 | T1 Suplantación | ATHN-04, ATHZ-02 | Operar sin sesión como personal de la clínica | Alta |
| PT-03 | T4 CSRF | SESS-05 | Modificar un dueño desde otro origen | Alta |
| PT-04 | T8 Sin TLS | CRYP-03, CRYP-01, CONF-07 | Leer datos personales en tránsito | Alta |
| PT-05 | T11 Credenciales | ATHN-02, CONF-02 | Entrar a la base con credenciales del repositorio | Alta |
| PT-06 | T2 Sesión | SESS-02, SESS-09 | Reutilizar la cookie `JSESSIONID` | Media |
| PT-07 | T12 Abuso | BUSL-05, BUSL-07 | Medir la saturación con búsquedas y paginación | Media |
| PT-08 | T13 Contenedor | CONF-01, CONF-02 | Verificar el endurecimiento de la imagen y de k8s | Media |
| PT-09 | T3 Asignación masiva | BUSL-02 | Sobrescribir `id` en los formularios | Media |
| PT-10 | T5 Inyección SQL | INPV-05 | Inyección en `lastName` | Media |
| PT-11 | XSS y SSTI | INPV-01, INPV-02, INPV-18 | Ejecutar scripts o expresiones de Thymeleaf | Media |
| PT-12 | Clickjacking | CLNT-09 | Enmarcar formularios en un sitio externo | Media |
| PT-13 | T10 Administración | CONF-05 | Enumerar Actuator y `/h2-console` | Media |
| PT-14 | T9 Errores | ERRH-01, ERRH-02 | Provocar errores; `/owners/999` hoy responde 500 | Baja |

**Cronograma:** cinco días en la semana del 7 de diciembre de 2026.

1. Preparación y reconocimiento.
2. Casos de prioridad Alta.
3. Casos Media sobre la aplicación.
4. Despliegue y repetición de hallazgos.
5. Reporte.

**Formato del reporte:** resumen ejecutivo, alcance, metodología, una ficha por hallazgo y trazabilidad. La ficha lleva ID, caso, WSTG, amenaza, ASVS, CVSS 3.1, pasos para reproducir, evidencia, impacto, recomendación y estado.

# Madurez final, lecciones aprendidas y próximos pasos

## Madurez final

La evaluación SAMM se repitió el 29 de noviembre de 2026 con las mismas 15 prácticas y la misma escala.

| Función | Inicial | Objetivo | Final | Objetivo cumplido |
|:----------------|--------:|---------:|-------:|:--------------------------------------------|
| Gobernanza | 0.3 | 1.3 | 1.3 | Sí |
| Diseño | 0.0 | 1.7 | 1.7 | Sí |
| Implementación | 1.7 | 2.0 | 1.7 | No: Despliegue seguro (SD) se queda en 1 |
| Verificación | 1.0 | 1.7 | 1.3 | No: Pruebas basadas en requisitos (RT) se quedan en 1 |
| Operaciones | 0.3 | 1.0 | 1.0 | Sí |
| **Global** | **0.67** | **1.53** | **1.40** | 13 de 15 prácticas |

- **Mayor salto: Diseño.** El modelo de amenazas, los requisitos y la arquitectura con límites de confianza pasaron de no existir a estar trazados y actualizados.
- **Despliegue seguro (SD):** no alcanza el objetivo porque los manifiestos de k8s siguen sin endurecer y no hay escaneo de IaC.
- **Pruebas basadas en requisitos (RT):** no lo alcanzan porque faltan pruebas automatizadas de los requisitos ASVS y el pentest no se ha ejecutado.
- Se añadió `SECURITY.md`, con el reporte privado de vulnerabilidades y los pasos de respuesta a incidentes.

## Lecciones aprendidas

1. **Un gate solo vale si se prueba que bloquea.** Para cada etapa se provocó un fallo real (secreto falso, Actuator expuesto, Tomcat vulnerable y regla de ZAP en `FAIL`) antes de confiar en el check verde.
2. **La alcanzabilidad cambia la priorización.** De 16 vulnerabilidades críticas por CVSS, solo una era P1 para PetClinic. Aun así, conviene actualizar todo lo que tiene corrección barata.
3. **La evidencia debe verificarse contra la configuración real.** Una captura mostraba una regla de protección que nunca se guardó; la API de GitHub reveló que `main` estaba desprotegida.
4. **Gitleaks revisa todo el historial.** Un secreto, aunque sea falso, no se arregla con un revert: hay que eliminarlo del historial de la rama antes de integrarla.
5. **Las actualizaciones automáticas necesitan revisión.** Checkstyle 14 requería Java 21 y `setup-java` 6 eliminó la distribución `adopt`. Probar las actualizaciones juntas con el pipeline completo evitó romper `main`.
6. **Las herramientas también fallan.** ZAP se cayó en el escaneo activo por falta de memoria compartida para Firefox, y GitHub Actions dejó de ejecutar workflows durante varios días. Documentar estos problemas ahorra tiempo al equipo.

## Próximos pasos

1. **Spring Security:** autenticación, autorización por roles y CSRF. Cierra T1, T4 y T14 y habilita el escaneo autenticado de ZAP.
2. **Endurecer el despliegue:** imagen propia en k8s, `securityContext`, límites de recursos, TLS en un Ingress con HSTS y credenciales fuera del repositorio. Cierra T8, T11 y T13.
3. **Cabeceras de seguridad:** CSP, `frame-ancestors`, `X-Content-Type-Options` y Permissions-Policy, y pasar sus reglas de ZAP a `FAIL`.
4. **Pruebas automatizadas de los requisitos ASVS** de validación de entrada y ejecución del plan de pentest.
5. **DefectDojo y Dependency-Track** como tablero central, para medir el tiempo de corrección.

## Declaración de uso de IA

Los tres integrantes usaron **Claude Code (Anthropic)** como asistente durante el proyecto:

- Redactar y revisar la documentación.
- Proponer la configuración del pipeline, del Dockerfile y de las reglas de ZAP.
- Analizar los resultados de las herramientas (Gitleaks, Semgrep, Grype y ZAP).
- Preparar los comandos de verificación.

El equipo revisó, ejecutó y validó cada cambio en el repositorio y en GitHub Actions, y puede explicar y defender todo lo entregado. Las evidencias, como corridas, capturas y reportes, provienen de ejecuciones reales sobre instancias propias.

## Referencias del repositorio

| Tema | Ubicación |
|:-----------------------------------|:------------------------------------------------------|
| Pipeline | `.github/workflows/devsecops.yml` |
| Reglas SAST y DAST | `.semgrep/petclinic-rules.yml`, `.zap/rules.tsv` |
| Imagen | `infra/Dockerfile` |
| Diseño, amenazas y madurez | `security/diseño/`, `security/threat-model/`, `security/madurez.md` |
| SBOM, VEX y priorización | `security/sbom/` |
| Política de bloqueo | `security/politica-de-bloqueo.md` |
| Plan de pentest y política de seguridad | `pentest-plan.md`, `SECURITY.md` |
| Evidencias y reportes | `evidencia/pipeline-devsecops.md`, `evidencia/dast/` |
