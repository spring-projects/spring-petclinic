# Plan de trabajo — Entrega final del 2 de diciembre de 2026

**Universidad Galileo · Desarrollo seguro de Spring PetClinic · 20 puntos**  
**Repositorio:** https://github.com/f-magdiel/spring-petclinic  
**Estado verificado:** 29 de noviembre de 2026, noche, con el PR #51 (`develop` → `main`) abierto y esperando aprobación  
**Ubicación:** este plan está en la raíz del repositorio (`plan-entrega-final.md`) y complementa `plan.md`  
**Propósito de esta versión:** traspaso a Persona 3. Persona 1 y Persona 2 terminaron su parte; Persona 3 completa la suya y cierra el proyecto.

Leyenda: `[x]` hecho y con evidencia · `[ ]` pendiente.

## 0. Resumen

| Integrante | Parte | Estado |
|---|---|---|
| Persona 1: Sergio Rolando Oliva del Valle | Pipeline, secretos, SAST, SCA, licencias, VEX, build, DAST y guardrails | **Completa** |
| Persona 2: Francisco Magdiel Asicona Mateo | Madurez, diseño, amenazas, priorización, pentest y documento técnico | **Completa** (el PDF tiene huecos marcados para Persona 3) |
| Persona 3: Sergio Geovany García Smith | IaC (Checkov y Trivy), quinta remediación, Dependency-Track, DefectDojo y publicación | **Pendiente** |

**Lo que falta para la rúbrica depende de Persona 3:**

- **Pipeline (6 pts):** faltan las etapas `iac` y publicación.
- **Remediación y gestión (2 pts):** faltan la quinta corrección y DefectDojo.
- **Diseño:** los controles de IaC de la matriz siguen pendientes.

**Hora límite:** se califica el último commit en `main` antes de la hora de entrega del 2 de diciembre. Hay que confirmar esa hora con el docente y congelar los cambios con margen.

## 1. Cómo trabajar en el repositorio

1. **Ramas:** cada tarea en una rama nueva desde `develop` → PR hacia `develop`, que no requiere aprobación → al final, PR de `develop` hacia `main`.
2. **`main` está protegida:**
   - Exige PR con **1 aprobación** de otro integrante y la rama al día.
   - Exige estos checks en verde: `secretos`, `sast`, `sca`, `build`, `dast` y `build (17)`.
   - Quien abre el PR no puede aprobarlo.
3. **Solo Persona 2 (admin) puede:**
   - Agregar checks obligatorios a `main` (por ejemplo `iac`).
   - Crear los secretos del CI (`DT_URL`, `DT_API_KEY`, `DD_URL`, `DD_API_KEY`).
   - Pídeselo cuando llegues a ese punto.
4. **Las capturas** van en `evidencia/` y siguen la numeración: la última es la **32**, así que empieza en la **33**. Cada sección nueva se agrega al final de `evidencia/pipeline-devsecops.md`, con el mismo formato de las anteriores: Entregable, Resultado observado y enlaces.
5. **Prueba de bloqueo:** cada gate nuevo necesita una evidencia de que bloquea de verdad.
   - Sube un commit temporal que lo haga fallar, captura la corrida roja y reviértelo.
   - Si es un secreto, no lo reviertas: elimínalo con force push en tu rama.
6. **NoHttp:** el build de Maven y Gradle falla si un archivo versionado contiene URLs `http://`. Los reportes con URLs `http` van en `evidencia/dast/`, que ya está excluida. Si creas otra carpeta de reportes, exclúyela en `pom.xml` y en `build.gradle`, igual que se hizo con `evidencia/dast/**`.
7. **Artefactos disponibles en cada corrida:**
   - `petclinic-image`: la imagen `petclinic:ci` en `.tar`.
   - `sbom.cdx.json`, `gitleaks-report`, `license-report` y `zap-baseline`.
   - Los SARIF de Semgrep y Grype van a Code scanning.

## 2. Lo que ya está hecho

### Persona 1 — PR #2, #3, #16 y #34 a #42

- [x] Gitleaks, Semgrep (regla propia) y Grype con gates reales y una evidencia de bloqueo cada uno.
- [x] SBOM CycloneDX, reporte de licencias informativo, VEX de CVE-2026-133325 y prueba `embeddedTomcatRunsWithoutClustering`.
- [x] `infra/Dockerfile` endurecido (JRE 17 por digest, usuario `10001`, `HEALTHCHECK`) y job `build`, que falla si la imagen corre como root.
- [x] Job `dast` con ZAP baseline y `.zap/rules.tsv` (FAIL, WARN e IGNORE), con prueba de bloqueo; ZAP full scan local y análisis de 5 hallazgos DAST.
- [x] Reporte de Gitleaks como artefacto y prueba de bloqueo.
- [x] Acciones fijadas por SHA en los cuatro workflows, permisos mínimos y protección de `main` verificada.
- [x] Política de bloqueo final y README. El umbral de `iac` quedó **propuesto** para Persona 3.
- [x] 4 remediaciones: Actuator (#2), Spring Boot 4.1.2 (#3), Tomcat 11.0.29 (#16) y acciones por SHA (#16).
- [x] Dependabot revisado: 13 actualizaciones aplicadas en el #41 y Checkstyle 14 descartado (requiere Java 21).

### Persona 2 — PR #45 a #50

- [x] Priorización SCA con CVSS, EPSS, KEV y alcanzabilidad: `security/sbom/priorizacion-sca.md`.
- [x] Modelo de amenazas y matriz actualizados (9 abiertas y 7 mitigadas) y Threat Dragon sincronizado.
- [x] Arquitectura y despliegue v2, DFD y requisitos ASVS actualizados.
- [x] `pentest-plan.md`, con 14 casos WSTG derivados del modelo.
- [x] Madurez SAMM final (0.67 → 1.40) y `SECURITY.md`, con el reporte privado de vulnerabilidades activo.
- [x] `documento/documento-tecnico.pdf` de 22 páginas, generado con `documento/generar-pdf.sh`.

## 3. Persona 3 — tareas en orden

### Paso 1. Job `iac`: Checkov y Trivy

**Objetivo:** escanear la IaC y la imagen en cada PR, con un gate real, **antes de corregir nada**, para tener el reporte "antes" de la remediación.

**Qué agregar en `.github/workflows/devsecops.yml`:**

- Un job `iac` con `needs: build`, `runs-on: ubuntu-latest` y `persist-credentials: false` en el checkout.
- Descargar `petclinic-image` con `actions/download-artifact@d3f86a106a0bac45b974a628896c90dbdf5c8093 # v4.3.0`, igual que `dast`.
- **Checkov** sobre `k8s/`, `infra/Dockerfile` y `.github/workflows/`, con salida SARIF o JSON. Usa la imagen oficial `bridgecrew/checkov` fijada por digest, como Gitleaks y ZAP.
- **`docker-compose.yml`:** Checkov no lo analiza. Usa KICS (`checkmarx/kics`), que sí soporta Docker Compose, o documenta en la política que se revisa a mano.
- **Trivy sobre la imagen**, con la imagen `aquasec/trivy` fijada por digest:
  - `trivy image --input petclinic-image.tar --severity HIGH,CRITICAL --ignore-unfixed --exit-code 1`
  - **Importante:** agrega `--vex security/sbom/vex/petclinic-tomcat.openvex.json`. Sin eso, Trivy bloqueará por CVE-2026-133325 (Tomcat), que ya tiene VEX.
- Publicar los reportes como artefacto `iac-reports` con `if: ${{ !cancelled() }}`. Sin `|| true` ni `continue-on-error`.

**Umbral**, el que está propuesto en `security/politica-de-bloqueo.md`:

- **Bloquea:** un check fallido de Checkov no exceptuado, o una vulnerabilidad High o Critical con corrección en la imagen según Trivy.
- **Solo avisa:** el resto.
- Las excepciones de Checkov van con `--skip-check` y su justificación en la política.

**Evidencia:**

- [ ] Captura 33: corrida con `iac` y sus reportes, con hallazgos de k8s como el reporte "antes".
- [ ] Captura 34: prueba de bloqueo de `iac`, en rojo.
- [ ] Pedir a Persona 2 que agregue `iac` como check obligatorio de `main`.

### Paso 2. Quinta remediación: manifiestos de k8s y `docker-compose.yml`

Elegir al menos una de estas correcciones; las dos suman.

**A. `k8s/petclinic.yml`** (amenaza T13):

- `securityContext` con `runAsNonRoot: true`, `runAsUser: 10001`, `allowPrivilegeEscalation: false`, `readOnlyRootFilesystem: true` y `capabilities: drop: ["ALL"]`.
- Con el sistema de archivos de solo lectura, monta un `emptyDir` en `/tmp`, porque Tomcat lo necesita.
- `resources.requests` y `resources.limits` de CPU y memoria.
- Cambiar la imagen externa `dsyer/petclinic` por la propia. En kind: `kind load docker-image petclinic:local` e `imagePullPolicy: Never`. Documéntalo en el README.

**B. `docker-compose.yml` y `k8s/db.yml`** (amenaza T11):

- Quitar `MYSQL_ROOT_PASSWORD=` vacío y `MYSQL_ALLOW_EMPTY_PASSWORD=true`.
- Leer las contraseñas de variables de entorno (`${MYSQL_PASSWORD}`) y publicar los puertos solo en `127.0.0.1`.
- Sacar el valor del Secret de `k8s/db.yml`: crearlo al desplegar con `kubectl create secret` y documentarlo.

**Evidencia:**

- [ ] PR de corrección con el reporte de Checkov antes y después (capturas 35 y 36).
- [ ] Agregar la fila 5 en la tabla "PR de remediación" de `evidencia/pipeline-devsecops.md`.

### Paso 3. Dependency-Track

- [ ] Levantarlo en local con su `docker-compose.yml` oficial (https://dependencytrack.org). Necesita unos 4.5 GB de RAM para Docker. **Ojo:** su frontend usa el puerto 8080, igual que PetClinic.
- [ ] Crear el proyecto `spring-petclinic` y subir `sbom.cdx.json`, descargado del artefacto de una corrida de `develop`.
- [ ] Configurar **al menos una política**. Por ejemplo, "severidad ≥ High", o una de licencias que marque las licencias no permitidas.
- [ ] Capturas 37 y 38: proyecto con componentes y vulnerabilidades, y política configurada.

### Paso 4. DefectDojo

- [ ] Levantarlo en local desde https://github.com/DefectDojo/django-DefectDojo con `docker compose up -d`. La contraseña de admin aparece en los logs del contenedor `initializer`. **Ojo:** también usa el 8080; no lo levantes a la vez que Dependency-Track sin cambiar puertos.
- [ ] Crear el producto `spring-petclinic` y un engagement para la entrega final.
- [ ] Importar los reportes de una corrida (artefactos y Code scanning):

  | Reporte | Tipo de escaneo en DefectDojo |
  |---|---|
  | `gitleaks.json` | Gitleaks Scan |
  | `semgrep.sarif` | SARIF |
  | Grype | Anchore Grype (JSON) o SARIF |
  | `zap-baseline.json` y `evidencia/dast/zap-full-scan.json` | ZAP Scan |
  | Checkov y Trivy | Checkov Scan y Trivy Scan |

- [ ] **Gestionar** los hallazgos:
  - Revisar los duplicados (el baseline y el full scan de ZAP repiten alertas).
  - Marcar como *Mitigated* los ya corregidos (Actuator, Tomcat, acciones por SHA).
  - Marcar como *Risk Accepted* las excepciones documentadas (VEX y reglas `WARN` de ZAP), con su justificación de `security/politica-de-bloqueo.md`.
- [ ] Capturas 39 y 40: hallazgos centralizados y un ejemplo de estado o excepción.

### Paso 5. Publicación desde el pipeline

GitHub Actions no alcanza servicios en `localhost`. Hay que elegir una opción:

**Opción 1 (recomendada si hay tiempo): runner propio solo para publicar.**

- Registrar un runner autoalojado en tu equipo, con una etiqueta propia (por ejemplo `petclinic-publicar`).
- Agregar un job `publicar` con `needs: [iac, dast]`, `if: ${{ !cancelled() && github.event.pull_request.head.repo.full_name == github.repository }}` y `runs-on: [self-hosted, petclinic-publicar]`.
- **Seguridad:** el repositorio es público. No permitas que el runner ejecute PR de forks. Los workflows de colaboradores externos ya requieren aprobación (*Require approval for all external contributors*, activado el 29-nov por Persona 2).
- **Registro del runner:** requiere un token de admin, válido por 1 hora. Pídeselo a Persona 2 justo cuando vayas a registrarlo.
- **SBOM a Dependency-Track:** `POST $DT_URL/api/v1/bom` con `X-Api-Key`, `autoCreate=true`, `projectName=spring-petclinic` y el SBOM.
- **Reportes a DefectDojo:** `POST $DD_URL/api/v2/reimport-scan/` con `Authorization: Token ...`, una vez por reporte y con el `scan_type` de la tabla del paso 4.
- Las claves van en los secretos del CI; pídeselos a Persona 2.

**Opción 2: carga manual documentada.** Pedir la aprobación del docente y declarar la limitación en el PDF y en la política. Una carga manual no demuestra por sí sola el job automático.

- [ ] Evidencia de recepción en las dos plataformas (captura 41) y, si aplica, la corrida con `publicar`.

### Paso 6. Actualizar la documentación

| Archivo | Qué cambiar |
|---|---|
| `security/politica-de-bloqueo.md` | Fila `iac`: de "propuesto" al umbral real. Agregar `iac` (y `publicar` si existe) a la lista de checks obligatorios y la evidencia de bloqueo de `iac`. |
| `security/threat-model/amenazas.md` | Matriz: T2, T8, T11 y T13 pasan de "IaC pendiente" a "Activo" con su evidencia. Si se corrigieron los manifiestos, T13 y T11 pueden pasar a "Mitigada": actualizar también el resumen (abiertas y mitigadas) y Threat Dragon. |
| `security/madurez.md` | Despliegue seguro (SD) puede subir de 1 a 2 si hay IaC con gate y manifiestos endurecidos; recalcular los promedios. Gestión de defectos (DM) mejora con DefectDojo. |
| `security/diseño/arquitectura.md` | Observaciones 3, 4, 5 y 7, y el texto de Kubernetes si cambia la imagen. |
| `README.md` | Cómo correr Checkov y Trivy, y cómo levantar Dependency-Track y DefectDojo en local. |
| `evidencia/pipeline-devsecops.md` | Una sección por paso, con las capturas 33 en adelante. |

### Paso 7. Completar el PDF

En `documento/documento-tecnico.md`, busca **`PENDIENTE (Persona 3)`** y reemplaza cada aparición:

| Sección | Qué escribir |
|---|---|
| 1. Resumen ejecutivo (párrafo "Estado del documento") | Borrar el párrafo cuando todo esté completo, y actualizar los números del resumen si cambian |
| 5.1 Arquitectura (filas `iac` y Publicación) | Qué publica cada job |
| 6.4 IaC e imagen | Resultados de Checkov y Trivy antes y después, y Dependency-Track con su política, con una o dos capturas |
| 7.1 Correcciones (fila 5) | Hallazgo, herramienta, PR, antes y después |
| 7.3 Gestión centralizada | DefectDojo: hallazgos importados, duplicados, estados y excepciones, y cómo llegan los reportes |
| 9.1 Madurez final | Ajustar si SD o DM cambian |

Después:

- [ ] Regenerar con `sh documento/generar-pdf.sh`. Requiere Docker y tarda unos 15 segundos.
- [ ] Revisar que no queden `PENDIENTE` y que tenga entre 15 y 25 páginas (hoy tiene 22).

### Paso 8. Cierre

- [ ] PR de `develop` hacia `main` con todo integrado, aprobado por Persona 1 o Persona 2, y todos los checks en verde.
- [ ] Confirmar que `main` tiene el PDF final y todos los enlaces funcionan.
- [ ] Congelar los cambios antes de la hora límite.
- [ ] Ensayar la defensa: cada integrante debe poder explicar todas las áreas.

## 4. Pendientes menores

| Tema | Acción |
|---|---|
| Integrar en `main` el trabajo de Persona 2 (PR #45 a #50) y este plan | [PR #51](https://github.com/f-magdiel/spring-petclinic/pull/51) abierto con todos los checks en verde. Falta que Persona 1 o Persona 3 lo apruebe y se fusione. |
| Dependabot #43 (imagen base Java 25) | Cerrar con `@dependabot ignore this major version`: el proyecto, las pruebas y el CI usan Java 17. |
| Dependabot #44 (plugin GraalVM 1.1.20) | Bajo riesgo: aprobar y fusionar si pasa los checks. |
| Equipo de tres | Confirmar con el docente; la rúbrica habla de "ambos integrantes". |
| DAST autenticado | PetClinic no tiene inicio de sesión. Pedir la excepción al docente o dejarlo en los próximos pasos, como ya dice el PDF. |
| Carnés y docente en la portada | Agregarlos en el encabezado YAML de `documento/documento-tecnico.md` si se requieren. |

## 5. Cronograma propuesto para Persona 3

| Fecha | Tareas |
|---|---|
| Dom 30 nov. | Paso 1 (job `iac` con reporte "antes" y prueba de bloqueo) y paso 2 (PR de la remediación 5) |
| Lun 1 dic. | Pasos 3 y 4 (Dependency-Track y DefectDojo), paso 5 (publicación o carga documentada) y paso 6 (documentación) |
| Mar 2 dic., mañana | Paso 7 (PDF) y paso 8 (PR a `main`, aprobación y congelar) |

## 6. Checklist contra la rúbrica

| Estado | Criterio | Puntos | Situación | Falta |
|---|---|---:|---|---|
| [x] | Diseño y requisitos | 3 | Completo y actualizado al 29-nov | — |
| [x] | Modelo de amenazas | 3 | 16 amenazas, seis categorías, mitigación y trazabilidad | Actualizar la matriz con IaC (paso 6) |
| [ ] | Pipeline | 6 | 5 de 7 etapas con reportes, SBOM y licencias | `iac` y publicación (pasos 1 y 5) |
| [x] | Guardrails | 2 | Gates reales, permisos mínimos, SHA, protección de `main` y política | Agregar `iac` a la política y a los checks |
| [ ] | Remediación y gestión | 2 | 4 correcciones y VEX | Quinta corrección y DefectDojo (pasos 2 y 4) |
| [x] | Pentest y madurez | 2 | Plan WSTG basado en amenazas y SAMM antes y después | — |
| [ ] | Defensa oral | 2 | — | Ensayo (paso 8) |

Puntos extra: ya hay una regla Semgrep propia (Actuator). El DAST autenticado no aplica sin inicio de sesión.

## 7. Referencias rápidas

| Necesito… | Dónde está |
|---|---|
| Ver cómo están hechos los jobs actuales | `.github/workflows/devsecops.yml` (`build` y `dast` son el modelo para `iac`) |
| Umbrales y excepciones | `security/politica-de-bloqueo.md` |
| Formato de las evidencias | `evidencia/pipeline-devsecops.md` (secciones del 29-nov al final) |
| Amenazas y matriz | `security/threat-model/amenazas.md`; para Threat Dragon, elegir el repo, la rama y el modelo "Spring PetClinic - Modelo de amenazas" sin guardar, y exportar el PNG |
| Priorización y VEX | `security/sbom/priorizacion-sca.md`, `security/sbom/vex/` |
| PDF | `documento/documento-tecnico.md` y `documento/generar-pdf.sh` |
