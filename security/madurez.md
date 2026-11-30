# Evaluación de madurez (OWASP SAMM v2)

Este documento tiene dos evaluaciones con las mismas 15 prácticas: la inicial (Fase 0, 18-nov-2026) y la [final](#evaluación-final-29-nov-2026) (Fase 8, 29-nov-2026), con la comparación entre ambas.

## Evaluación inicial (18-nov-2026)

**Fecha de la evaluación:** 18-nov-2026
**Alcance:** repositorio `f-magdiel/spring-petclinic` (aplicación, pipeline y manifiestos de despliegue).
**Escala:** 0 = sin práctica, 1 = práctica inicial y ad hoc, 2 = definida y repetible, 3 = optimizada y medida.
**Objetivo:** nivel que queremos demostrar en la entrega final del 2-dic-2026. Se repite la evaluación en la Fase 8 para comparar.

### Resumen

| Función | Prácticas | Promedio actual | Promedio objetivo |
|---|---|---|---|
| Gobernanza | 3 | 0.3 | 1.3 |
| Diseño | 3 | 0.0 | 1.7 |
| Implementación | 3 | 1.7 | 2.0 |
| Verificación | 3 | 1.0 | 1.7 |
| Operaciones | 3 | 0.3 | 1.0 |

### Gobernanza

| Práctica | Actual | Objetivo | Justificación |
|---|---|---|---|
| Estrategia y métricas (SM) | 0 | 1 | No hay plan de seguridad ni métricas. Se definirá una política de bloqueo y se medirán hallazgos abiertos y corregidos. |
| Políticas y cumplimiento (PC) | 1 | 2 | Existe `security/politica-de-bloqueo.md`, pero solo cubre el pipeline. Faltan requisitos de seguridad formales (ASVS) y un registro de excepciones. |
| Educación y guía (EG) | 0 | 1 | El equipo no tiene guías de codificación segura. Se documentan los requisitos ASVS aplicables a PetClinic como guía mínima. |

### Diseño

| Práctica | Actual | Objetivo | Justificación |
|---|---|---|---|
| Evaluación de amenazas (TA) | 0 | 2 | No hay modelo de amenazas. Se hará un modelo STRIDE con 12 o más amenazas a partir del DFD de `security/diseño/dfd.md`. |
| Requisitos de seguridad (SR) | 0 | 2 | Los únicos controles actuales son validaciones de Bean Validation. Se definen 10 o más requisitos ASVS verificables. |
| Arquitectura de seguridad (SA) | 0 | 1 | Hay diagrama de arquitectura nuevo, pero la aplicación no tiene autenticación, TLS ni cabeceras de seguridad por diseño. Se documentan los límites de confianza y se endurece el despliegue. |

### Implementación

| Práctica | Actual | Objetivo | Justificación |
|---|---|---|---|
| Construcción segura (SB) | 2 | 2 | El workflow `devsecops.yml` genera SBOM CycloneDX, escanea con Grype y falla con High o Critical con corrección. |
| Despliegue seguro (SD) | 1 | 2 | El pipeline usa permisos mínimos y acciones fijadas por SHA. Los manifiestos k8s y docker-compose tienen contraseñas en claro y no tienen `securityContext`. |
| Gestión de defectos (DM) | 2 | 2 | Los hallazgos de Semgrep y Grype se publican en Code scanning y se corrigen por PR (#2 Actuator, #3 Spring Boot 4.1.2), con evidencia en `evidencia/`. Falta priorización con CVSS, EPSS y KEV, y un tablero central (DefectDojo), que se tratarán como mejora dentro del mismo nivel. |

### Verificación

| Práctica | Actual | Objetivo | Justificación |
|---|---|---|---|
| Evaluación de arquitectura (AA) | 0 | 1 | No se ha revisado la arquitectura. El DFD y el modelo STRIDE servirán como primera revisión. |
| Pruebas basadas en requisitos (RT) | 1 | 2 | Hay pruebas unitarias y de integración del código de negocio, pero ninguna prueba de seguridad ligada a requisitos. Se añadirán pruebas para los requisitos ASVS de validación de entrada. |
| Pruebas de seguridad (ST) | 2 | 2 | SAST (Semgrep con una regla propia contra la exposición de Actuator) y SCA (Grype) corren en cada PR hacia `develop` y `main`, y publican SARIF en Code scanning. Se añadirán DAST (ZAP) e IaC. |

### Operaciones

| Práctica | Actual | Objetivo | Justificación |
|---|---|---|---|
| Gestión de incidentes (IM) | 0 | 1 | No hay plan de respuesta ni contacto de seguridad. Se agregará un `SECURITY.md` mínimo si el tiempo lo permite. |
| Gestión del entorno (EM) | 1 | 2 | El SBOM cubre el inventario de dependencias; Dependabot está pendiente de configurar. La configuración del entorno (Actuator, contraseñas, TLS) no está endurecida ni verificada. |
| Gestión operativa (OM) | 0 | 0 | Fuera del alcance académico: no hay operación productiva ni gestión de datos en producción. |

### Qué cambia entre hoy y el 2-dic

- **Mayor salto:** Diseño (de 0 a 2) con el modelo de amenazas y los requisitos ASVS.
- **Refuerzo:** Verificación y Construcción segura con DAST, IaC y SBOM publicado en Dependency-Track.
- **Aceptado sin cambio:** Gestión operativa (OM), porque PetClinic no se opera en producción.

## Evaluación final (29-nov-2026)

**Fecha de la evaluación:** 29-nov-2026, después de integrar en `main` los PR #34 a #48.
**Método:** se repiten las mismas 15 prácticas con la misma escala. Cada nivel final se justifica con evidencia del repositorio o de GitHub. Si la evidencia no alcanza para el objetivo, se deja el nivel inicial.

### Resumen por función

| Función | Inicial | Objetivo | Final | Objetivo cumplido |
|---|---:|---:|---:|---|
| Gobernanza | 0.3 | 1.3 | 1.3 | Sí |
| Diseño | 0.0 | 1.7 | 1.7 | Sí |
| Implementación | 1.7 | 2.0 | 1.7 | No (falta Despliegue seguro) |
| Verificación | 1.0 | 1.7 | 1.3 | No (faltan Pruebas basadas en requisitos) |
| Operaciones | 0.3 | 1.0 | 1.0 | Sí |
| **Global (15 prácticas)** | **0.67** | **1.53** | **1.40** | 13 de 15 prácticas en su objetivo |

### Comparación por práctica

| Función | Práctica | Inicial | Objetivo | Final | Evidencia |
|---|---|---:|---:|---:|---|
| Gobernanza | Estrategia y métricas (SM) | 0 | 1 | 1 | Hay un plan con objetivos y responsables y una [política de bloqueo](politica-de-bloqueo.md) con umbrales. Se miden hallazgos y su resolución: 55 vulnerabilidades SCA priorizadas y resueltas, 16 amenazas (9 abiertas y 7 mitigadas) y las remediaciones con evidencia en el [registro](../evidencia/pipeline-devsecops.md). |
| Gobernanza | Políticas y cumplimiento (PC) | 1 | 2 | 2 | La política cubre cada etapa (secretos, SAST, SCA, licencias, build y DAST), justifica sus umbrales y lleva un registro de excepciones vigentes. Hay 25 requisitos ASVS verificables, y la protección de `main` obliga a cumplir la política en cada PR. |
| Gobernanza | Educación y guía (EG) | 0 | 1 | 1 | Los [requisitos ASVS](diseño/requisitos-asvs.md) sirven de guía mínima. El README explica cómo ejecutar el pipeline, la imagen y ZAP en local, y Semgrep se usa en el IDE y en local (capturas `semgrep-vscode.png` y 04). |
| Diseño | Evaluación de amenazas (TA) | 0 | 2 | 2 | [Modelo STRIDE](threat-model/amenazas.md) en Threat Dragon con 16 amenazas, método de prioridad y matriz de trazabilidad. Se actualizó con los cambios del 29-nov: T7 y T9 mitigadas, con estado y evidencia de cada control. El [plan de pentest](../pentest-plan.md) se deriva del modelo. |
| Diseño | Requisitos de seguridad (SR) | 0 | 2 | 2 | 25 requisitos ASVS con verificación concreta y estado, trazados a amenazas y controles. Los requisitos de dependencias se verifican con SBOM, Grype, VEX y Dependabot. |
| Diseño | Arquitectura de seguridad (SA) | 0 | 1 | 1 | [Arquitectura](diseño/arquitectura.md) y [DFD](diseño/dfd.md) actualizados, con límites de confianza, imagen endurecida (base mínima fijada por digest y usuario no root) y observaciones de seguridad con su estado. No llega a 2 porque la aplicación sigue sin autenticación, TLS ni cabeceras de seguridad. |
| Implementación | Construcción segura (SB) | 2 | 2 | 2 | Cada PR genera el SBOM, construye la imagen con el mismo JAR que se escaneó y probó, y falla si la imagen corre como root. Todas las acciones de los cuatro workflows están fijadas por SHA y Dependabot las actualiza. |
| Implementación | Despliegue seguro (SD) | 1 | 2 | **1** | La imagen se verifica en el CI (no root y DAST contra la imagen). Aun así, los manifiestos de `k8s/` usan una imagen externa, no tienen `securityContext` y guardan la contraseña en claro, y todavía no hay escaneo de IaC. **Objetivo no alcanzado:** depende del job `iac` y de las remediaciones de Persona 3. |
| Implementación | Gestión de defectos (DM) | 2 | 2 | 2 | Los hallazgos se priorizan con CVSS, EPSS, KEV y alcanzabilidad ([priorización](sbom/priorizacion-sca.md)). Se corrigen por PR con evidencia antes y después (Actuator, Spring Boot 4.1.2, Tomcat 11.0.29 y acciones por SHA), y hay un caso VEX respaldado por una prueba. Falta un tablero central (DefectDojo). |
| Verificación | Evaluación de arquitectura (AA) | 0 | 1 | 1 | El DFD y el modelo STRIDE se revisaron y actualizaron con la arquitectura de despliegue v2, y las observaciones de seguridad indican su estado. |
| Verificación | Pruebas basadas en requisitos (RT) | 1 | 2 | **1** | Hay avances: la prueba `embeddedTomcatRunsWithoutClustering` respalda el VEX, las reglas `FAIL` y `WARN` de ZAP están trazadas a amenazas y el plan de pentest tiene un caso por amenaza. **Objetivo no alcanzado:** no se añadieron pruebas automatizadas para los requisitos ASVS de validación de entrada y el pentest no se ha ejecutado. |
| Verificación | Pruebas de seguridad (ST) | 2 | 2 | 2 | SAST, SCA y DAST corren en cada PR con gates reales y una evidencia de bloqueo por etapa (Gitleaks, Semgrep, Grype y ZAP). El ZAP full scan con escaneo activo se ejecutó en local. Falta IaC. |
| Operaciones | Gestión de incidentes (IM) | 0 | 1 | 1 | [`SECURITY.md`](../SECURITY.md) define cómo reportar vulnerabilidades en privado, los plazos de respuesta y los pasos de respuesta a incidentes: detectar, contener, corregir, comunicar y aprender. |
| Operaciones | Gestión del entorno (EM) | 1 | 2 | 2 | Dependabot vigila Maven, Gradle, GitHub Actions y las dos imágenes base, con alertas y actualizaciones de seguridad activas. Sus PR se revisan con el pipeline completo y las decisiones se documentan (PR #41: Checkstyle 14 se descarta porque requiere Java 21). La exposición de Actuator está restringida y verificada por ZAP. Queda pendiente endurecer la configuración de k8s. |
| Operaciones | Gestión operativa (OM) | 0 | 0 | 0 | Sin cambio: fuera del alcance académico, porque no hay operación productiva. |

### Qué cambió

- **Mayor salto: Diseño, de 0.0 a 1.7.** El modelo de amenazas, los requisitos ASVS y la arquitectura con límites de confianza pasaron de no existir a estar documentados, trazados y actualizados.
- **Gobernanza y Operaciones** alcanzaron su objetivo con la política de bloqueo completa, el registro de excepciones, Dependabot y `SECURITY.md`.
- **Brechas:** Despliegue seguro (SD) y Pruebas basadas en requisitos (RT) se quedan en 1. Si antes de la entrega se incorporan el job `iac` y la corrección de los manifiestos de k8s, SD puede subir a 2 y esta evaluación se actualiza.

### Próximos pasos

1. **Autenticación y autorización con Spring Security:** cerraría T1, T4 y T14, habilitaría el escaneo autenticado de ZAP y elevaría Arquitectura de seguridad (SA).
2. **Escaneo de IaC y manifiestos de k8s endurecidos:** `securityContext`, límites de recursos, imagen propia y Secret fuera del repositorio. Elevaría Despliegue seguro (SD) a 2.
3. **Pruebas automatizadas de los requisitos ASVS de validación de entrada y ejecución del plan de pentest:** elevarían Pruebas basadas en requisitos (RT) a 2.
4. **DefectDojo como tablero central** para medir el tiempo de corrección y avanzar en Estrategia y métricas (SM) y Gestión de defectos (DM).

> **Nota:** los niveles son una autoevaluación del equipo basada en la evidencia del repositorio. Las dos evaluaciones usan las mismas prácticas y la misma escala.
