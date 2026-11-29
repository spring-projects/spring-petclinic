# Evidencia del pipeline DevSecOps

## Paso 1 · Escaneo de secretos con Gitleaks

**Entregable.** El job `secretos` está definido en [`.github/workflows/devsecops.yml`](../.github/workflows/devsecops.yml). GitHub Actions lo ejecuta al abrir o actualizar un pull request con destino a `develop` o `main`.

**Cómo funciona.** GitHub Actions descarga el repositorio con su historial de Git y ejecuta Gitleaks con permisos de solo lectura. Gitleaks busca posibles contraseñas, tokens y llaves en los commits, incluso si esos valores se borraron de la versión actual del archivo. Si detecta un posible secreto, el job falla y los valores detectados se ocultan en el log. El escaneo usa la imagen oficial fijada por digest y no requiere configurar una clave de API.

**Resultado observado.** En la corrida de GitHub Actions que se muestra abajo, el job `secretos` terminó en verde en 12 segundos. La captura sirve como evidencia de la ejecución del escaneo de secretos.

![Job secretos completado en GitHub Actions en 12 segundos](gitleaks.png)

**Para la defensa.** GitHub Actions ejecuta el workflow del PR. Gitleaks realiza el análisis del historial y su resultado determina si el check pasa o falla. Si configuramos el check como obligatorio en la rama destino, un fallo impide fusionar el PR.

## Paso 2 · Análisis estático con Semgrep

**Entregable.** El job `sast` ejecuta Semgrep con una [regla propia de PetClinic](../.semgrep/petclinic-rules.yml). Semgrep lee los archivos del repositorio y compara su contenido con las reglas configuradas. El análisis se ejecuta sin iniciar la aplicación.

**Qué revisa esta primera regla.** Busca la propiedad `management.endpoints.web.exposure.include=*` en los archivos `application*.properties` de `src/main/resources`. El asterisco permite exponer por HTTP todos los endpoints de monitoreo y diagnóstico disponibles de Spring Boot Actuator. La regla reporta esta configuración con severidad `ERROR` y el job falla si la detecta.

**Resultado observado.** En la corrida #3 del workflow DevSecOps para el PR #1, `secretos` pasó y `sast` falló. Semgrep ejecutó una regla sobre tres archivos y reportó un hallazgo bloqueante, `semgrep.petclinic-actuator-wildcard-exposure`, en la [línea 21 de `application.properties`](../src/main/resources/application.properties#L21). El análisis se completó y el código de salida `1` hizo que GitHub Actions marcara el job en rojo.

![Corrida 3 del workflow DevSecOps con secretos en verde y sast en rojo](semgrep.png)

**Aviso de la regla.** Semgrep recomendó indicar que la ruta de los archivos se cuenta desde la raíz del repositorio. Se agregó `/` al inicio del patrón. Queda pendiente comprobar el ajuste en la próxima corrida.

## Paso 3 · Corrección de la exposición de Actuator

En `fix/actuator-exposure` se cambió el valor de `management.endpoints.web.exposure.include` de `*` a `health,info` en [`application.properties`](../src/main/resources/application.properties#L20). Con este cambio, la exposición web de Actuator se limita a los endpoints de salud e información.

**Resultado observado.** En la corrida #5 del workflow DevSecOps para el PR #2 hacia `develop`, `secretos` y `sast` pasaron. El workflow terminó en 20 segundos. El resultado de `sast` confirma que la regla de Actuator ya no generó el hallazgo bloqueante documentado en el paso 2.

![Corrida 5 del workflow DevSecOps con secretos y sast en verde](fix_actuator.png)

## Paso 4 · Inventario de dependencias con Syft

**Entregable.** El job `sca` empaqueta PetClinic con Maven y ejecuta Syft sobre el JAR generado. Syft identifica los componentes incluidos en el paquete y publica su inventario en formato CycloneDX JSON como artefacto `sbom.cdx.json`. El job usa Java 17, que es la versión declarada en el POM, y omite las pruebas en esta compilación dedicada al inventario.

**Resultado observado.** El job `sca` pasó en 55 segundos. El [SBOM descargado](sbom.cdx.json) se pudo leer como JSON y declara el formato CycloneDX 1.7. El inventario contiene 94 componentes, de los cuales 93 están clasificados como bibliotecas. Entre ellas figuran Spring Boot 4.1.0, Tomcat embebido 11.0.22 y H2 2.4.240.

![Checks del PR en verde, incluido el job sca](SCA.png)

## Paso 5 · Análisis de vulnerabilidades con Grype

**Entregable.** El job `sca` ejecuta Grype sobre el SBOM que Syft genera en la misma corrida. Grype compara los componentes con la base de vulnerabilidades de Anchore sin usar `NVD_API_KEY`.

**Política de bloqueo.** `--only-fixed` limita el bloqueo a hallazgos con corrección disponible y `--fail-on high` hace fallar el job cuando alguno tiene severidad `High` o `Critical`. La tabla del log muestra también hallazgos filtrados, como los que todavía no tienen corrección.

**Incidencia de empaquetado.** El primer intento se detuvo antes del análisis porque `NoHttp` detectó seis URLs del esquema y de licencias en la copia generada `evidencia/sbom.cdx.json`. Maven y Gradle excluyen específicamente esa copia de la entrada de `NoHttp` para conservar el artefacto original.

**Resultado observado.** Tras el ajuste, `sca` completó el empaquetado y la generación del SBOM. Grype analizó el inventario en 53 segundos y devolvió el código de salida `2` porque encontró dependencias con hallazgos `High` o `Critical` y correcciones disponibles. El log reportó hallazgos bloqueantes en Tomcat embebido, Spring MVC, Jackson y el controlador JDBC de PostgreSQL. Este resultado documenta que la política de bloqueo se aplicó. La remediación se comprobará con un SBOM nuevo y otra corrida del mismo check.

![Evidencia de la corrida de SCA](sbom%20y%20politica%20de%20bloqueo.png)

## Paso 6 · Actualización de dependencias

Spring Boot se actualizó de `4.1.0` a `4.1.2` en Maven y Gradle. La versión reúne las actualizaciones de Tomcat embebido `11.0.27`, Spring MVC `7.0.10`, Jackson `3.1.7` y PostgreSQL JDBC `42.7.14`. [Versiones gestionadas por Spring Boot](https://docs.spring.io/spring-boot/appendix/dependency-versions/coordinates.html)

**Resultado observado.** En la corrida DevSecOps #12 del PR #3, `secretos`, `sast` y `sca` pasaron. `sca` tardó 1 minuto y 21 segundos e incluyó el empaquetado, la publicación del SBOM y el análisis de Grype. Con el mismo umbral, Grype no detectó hallazgos bloqueantes en esa corrida.

![Corrida DevSecOps 12 con el análisis de Grype en verde](sbom%20y%20politica%20de%20bloqueo%20solucionada.png)

**Verificación pendiente.** Confirmar los checks independientes de Maven y Gradle en el PR. El SBOM del paso 4 conserva el inventario anterior a la actualización. El inventario actualizado está disponible como artefacto de la corrida #12.

## Paso 7 · Publicación de Semgrep en Code scanning

Semgrep escribe sus resultados en `semgrep.sarif`. GitHub Actions publica ese reporte en Code scanning para los PR con origen y destino en el mismo repositorio. Si Semgrep genera el reporte y detecta un hallazgo bloqueante, el job conserva el código de salida y publica el SARIF de esa corrida. El permiso `security-events: write` se concede al job `sast`.

**Resultado observado.** En la corrida DevSecOps #14 del PR #3 hacia `develop`, el job `sast` terminó en verde en 25 segundos. El paso **Publicar SARIF en GitHub Code scanning** validó `semgrep.sarif` y completó la carga de resultados.

![Publicación del SARIF en la corrida DevSecOps #14](publicar%20SARIF.png)

**Verificación en GitHub.** En **Security → Code scanning**, el filtro **Semgrep OSS** muestra `0` alertas en la vista consultada. El resultado es consistente con la corrección de Actuator documentada en el paso 3.

## Paso 8 · Política de bloqueo

La [política de bloqueo](../security/politica-de-bloqueo.md) describe cuándo falla cada check y qué configuración requiere GitHub para impedir el merge. La aplicación de checks obligatorios se verifica en la protección de la rama destino.

## Paso 9 · Publicación de Grype en Code scanning

Grype genera `grype.sarif` y mantiene la tabla en el log del job `sca`. En los PR que se originan en el mismo repositorio, GitHub Actions publica el reporte en la categoría `grype` si se generó. Si Grype devuelve código `2` por un hallazgo que supera el umbral, `sca` conserva ese fallo y el paso de publicación aún puede ejecutarse.

**Resultado observado.** El job `sca` terminó en verde en 1 minuto y 37 segundos. Grype mostró `No vulnerabilities found` con la configuración de esa corrida y el paso **Publicar SARIF de Grype en GitHub Code scanning** confirmó la carga con `Successfully uploaded results`.

![Publicación exitosa del SARIF de Grype en GitHub Actions](Publicar%20SARIF%20de%20Grype.png)

## Paso 10 · Evidencia de Semgrep en VS Code

Para capturar el hallazgo en el editor, se usa una copia local de la regla de Semgrep y de `application.properties` del commit anterior a `abb5c6d`, que todavía contiene `include=*`. La extensión usa la regla del repositorio como configuración local y el análisis completo del espacio de trabajo incluye la línea aunque no tenga cambios locales. [Documentación de la extensión Semgrep](https://github.com/semgrep/semgrep-vscode/blob/develop/README.md)

**Resultado observado.** Semgrep reportó en el panel **Problems** de VS Code que Spring Boot Actuator estaba completamente habilitado. La captura muestra el hallazgo y la configuración subrayada en la línea 21 de `application.properties`.

![Hallazgo de Spring Boot Actuator detectado por Semgrep en VS Code](semgrep-vscode.png)

## Paso 11 · Validación del PR hacia main

La captura de GitHub muestra **7 checks exitosos** y ningún conflicto con la rama base.

| Check | Resultado |
| --- | --- |
| DevSecOps / secretos | Exitoso en 10 s |
| DevSecOps / sast | Exitoso en 27 s |
| DevSecOps / sca | Exitoso en 1 min |
| Code scanning / grype | Exitoso en 3 s, sin alertas nuevas en los cambios del PR |
| Code scanning / Semgrep OSS | Exitoso en 4 s, sin alertas nuevas en los cambios del PR |
| Java CI with Gradle / build (17) | Exitoso en 1 min |
| Java CI with Maven / build (17) | Exitoso en 1 min |

![Siete checks exitosos y ningún conflicto en el PR hacia main](PR%20a%20main.png)

## Análisis de cinco hallazgos SAST para la entrega final

El job de CI usa una regla local de severidad `ERROR` sobre
`src/main/resources` y genera SARIF. El escaneo local con Semgrep 1.185.0
y el conjunto `p/default` reportó 19 alertas. La tabla incluye el caso
histórico de Actuator y cuatro alertas del escaneo local, seleccionadas
para cubrir reglas distintas.

[Alcance del análisis en CI](03-sast-alcance-actual.png) ·
[Resumen del escaneo local](04-sast-escaneo-local.png)

| Hallazgo | Clasificación | Causa y evidencia |
|---|---|---|
| Exposición de Actuator | Verdadero positivo, corregido | `include=*` permitía exponer por HTTP todos los endpoints disponibles de Actuator. El PR #2 limitó la lista a `health,info`. El job pasó de un hallazgo bloqueante a cero con la misma regla. [Antes](01-sast-actuator-antes.png) · [Después](02-sast-actuator-despues.png) · [Job fallido](https://github.com/f-magdiel/spring-petclinic/actions/runs/44244045468/job/134598544705) · [Job exitoso](https://github.com/f-magdiel/spring-petclinic/actions/runs/44244882740/job/134601315470) |
| Acciones de GitHub con etiquetas mutables | Verdadero positivo | En `deploy-and-test-cluster.yml`, `actions/checkout@v2` y `helm/kind-action@v1` se resuelven mediante etiquetas que pueden cambiar de commit. [Captura](05-sast-acciones-etiqueta-antes.png) |
| Escalación de privilegios en Kubernetes | Verdadero positivo de configuración | El contenedor de `k8s/petclinic.yml` omite `securityContext.allowPrivilegeEscalation: false`. [Captura](06-sast-k8s-escalacion-antes.png) |
| Uso de `sudo` en el Dockerfile de desarrollo | Verdadero positivo de la regla | `.devcontainer/Dockerfile` usa `sudo` para crear directorios y cambiar su propietario durante la construcción. El hallazgo corresponde al entorno de desarrollo. [Captura](07-sast-devcontainer-sudo.png) |
| Alerta de CSRF de Django en una plantilla Thymeleaf | Falso positivo de la regla | La regla espera un token con sintaxis de Django, pero el formulario usa Thymeleaf, como muestra `th:object`. La protección CSRF de PetClinic requiere una revisión independiente. [Captura](08-sast-crsf-thymeleaf.png) |

## Validación del SBOM para la entrega final

En la corrida DevSecOps #33 del PR #9, el job `sca` terminó en verde y
GitHub Actions publicó el artefacto `sbom.cdx.json`. El ZIP descargado
contiene un inventario CycloneDX 1.7 con 95 componentes.

[Corrida de GitHub Actions](https://github.com/f-magdiel/spring-petclinic/actions/runs/44442065495) ·
[Captura del artefacto](09-sca-sbom-artefacto-png.png) ·
[ZIP descargado](sbom.cdx.json.zip)

En la misma corrida, Grype 0.121.3 analizó `sbom.cdx.json` en 53 segundos.
El log mostró `No vulnerabilities found` con el filtro `--only-fixed` y el
umbral `--fail-on high`, que bloquea por hallazgos High o Critical con
corrección disponible. El job `sca` terminó en verde y el paso de
publicación de SARIF en GitHub Code scanning se completó.

[Captura del análisis](10-sca-grype-resultado.png) ·
[Job sca](https://github.com/f-magdiel/spring-petclinic/actions/runs/44442065495/job/135285059598)

### Cobertura de licencias del SBOM

En el SBOM de la corrida #33, 93 de 95 componentes tienen al menos una
entrada en el campo `licenses`. De los dos componentes sin ese campo
poblado, uno corresponde a la biblioteca Thymeleaf `3.1.5.RELEASE` y el
otro al archivo JAR de PetClinic, catalogado como `file`. Por tanto, 93
de las 94 bibliotecas tienen metadatos de licencia. La entrada de
Thymeleaf queda pendiente de confirmar en los metadatos del proyecto
publicador. Este conteo mide la cobertura del inventario.

[Captura de los conteos](11-sca-cobertura-licencias.png)

### Publicación del reporte de licencias con el bloqueo de Grype activo

Grype detectó vulnerabilidades High y Critical en Tomcat embebido
`11.0.27` y devolvió el código de salida 2. El log indicó `11.0.29`
como versión corregida en la rama 11.0.x. El job `sca` quedó en rojo.
En esa misma corrida, los pasos de generación y publicación del
reporte de licencias terminaron correctamente y GitHub Actions mostró
el artefacto `license-report`.

[Bloqueo de Grype](12-sca-grype-bloqueo-tomcat.png) ·
[Artefacto de licencias](13-sca-artefacto-licencias.png) ·
[Corrida DevSecOps del PR #16](https://github.com/f-magdiel/spring-petclinic/actions/runs/46188283996?pr=16)

### Reescaneo con Tomcat 11.0.29

Tras actualizar Tomcat embebido de `11.0.27` a `11.0.29`, el log
de Grype confirmó la nueva versión. Los hallazgos anteriores ya no
aparecieron en la tabla compartida. El job siguió bloqueado con código
2 por `CVE-2026-133325`. Grype indicó `11.0.30` como versión
corregida y [Apache la lista como pendiente de publicación](https://tomcat.apache.org/security-11.html#Fixed_in_Apache_Tomcat_11.0.30).

El aviso afecta a la comunicación de clúster de Tomcat con TLS 1.3 y
PSK. La revisión de los archivos versionados de aplicación y despliegue
no encontró esa configuración. La aplicabilidad queda pendiente de
confirmar en el despliegue efectivo. El umbral de Grype sigue vigente.

[Captura del reescaneo con Tomcat 11.0.29 y el bloqueo pendiente](14-sca-grype-tomcat-despues.png)

La prueba de integración local arrancó PetClinic y comprobó que el motor
y el host de Tomcat embebido operan sin clustering. Este resultado respalda
el [VEX del JAR](../security/sbom/vex/petclinic-tomcat.openvex.json).
Tras ajustar el identificador del VEX al PURL de
`tomcat-embed-core@11.0.29`, la corrida del PR #16 terminó con
`secretos`, `sast` y `sca` en verde y publicó `sbom.cdx.json` y
`license-report`. El log de Grype muestra `CVE-2026-133325` en
`tomcat-embed-core@11.0.29` como `suppressed by VEX` y el job
`sca` pasó. Queda pendiente verificar la configuración en la imagen
final de despliegue.

[Prueba local de Tomcat sin clustering](16-tomcat-sin-clustering.png) ·
[Resumen de la corrida exitosa](17-sca-grype-vex-verificado.png) ·
[Log de Grype con el VEX aplicado](18-sca-grype-detalle-vex.png) ·
[Job `sca` exitoso del PR #16](https://github.com/f-magdiel/spring-petclinic/actions/runs/46191845528/job/141124207070)

### Fijación de acciones de GitHub por SHA

Se fijaron por SHA completo siete referencias de acciones en los workflows
de Maven, Gradle y Kubernetes. La comparación antes y después muestra el
cambio para `actions/checkout` y `helm/kind-action` en el workflow de
Kubernetes. La captura de checks muestra cinco comprobaciones exitosas:
los tres jobs de DevSecOps y los resultados de Code scanning de Grype y
Semgrep. En el PR de integración hacia `main`, también pasaron los
builds de Maven y Gradle con Java 17, para un total de siete checks
exitosos. Gradle completó el build tras alinear su exclusión de NoHttp
con la de Maven para el SBOM generado en `security/sbom/sbom.cdx.json`.

[Configuración anterior](05-sast-acciones-etiqueta-antes.png) ·
[Configuración con SHA](15-sast-acciones-sha-despues.png) ·
[Checks de DevSecOps y Code scanning](19-checks-acciones-sha.png) ·
[Checks de integración hacia main](20-checks-maven-gradle-main.png) ·
[PR #15 de integración hacia main](https://github.com/f-magdiel/spring-petclinic/pull/15)

### PR de remediación de Persona 1

| Corrección | PR | Antes | Después |
|---|---|---|---|
| Limitar la exposición web de Actuator a `health,info` | [PR #2](https://github.com/f-magdiel/spring-petclinic/pull/2) | [Semgrep bloqueó `include=*`](01-sast-actuator-antes.png) | [Semgrep pasó con la lista restringida](02-sast-actuator-despues.png) |
| Fijar siete referencias de acciones por SHA completo | [PR #16](https://github.com/f-magdiel/spring-petclinic/pull/16) | [Referencias por etiqueta](05-sast-acciones-etiqueta-antes.png) | [Referencias por SHA](15-sast-acciones-sha-despues.png) y [checks de integración del PR #15](20-checks-maven-gradle-main.png) |

### Protección de la rama main

La primera captura de este control mostraba el formulario de un ruleset
que no llegó a guardarse. El 29 de noviembre la API de GitHub respondía
*Branch not protected* para `main` y no había rulesets, así que la
protección no estaba activa. Ese mismo día se configuró una regla de
protección de rama y las capturas 21 y 21b se reemplazaron por la
configuración vigente:

- Cambios solo por pull request, con 1 aprobación.
- La rama debe estar al día con `main` antes de fusionar.
- Checks obligatorios: `secretos`, `sast`, `sca`, `build (17)`, `build` y
  `dast`.
- Force push y borrado de la rama bloqueados.
- La regla no se aplica a administradores.

La configuración se puede verificar con
`gh api repos/f-magdiel/spring-petclinic/branches/main/protection`. El
detalle está en la [política de bloqueo](../security/politica-de-bloqueo.md#protección-de-la-rama-main).

**Resultado observado.** El PR #39, que integra `develop` en `main`,
pasó los 9 checks pero quedó bloqueado con *Review required* y
*Merging is blocked* hasta recibir la aprobación de otro integrante con
permiso de escritura. Quien abre el PR no puede aprobarlo.

[Pull request y aprobación obligatorios](21-proteccion-main.png) ·
[Checks obligatorios y rama al día](21b-proteccion-main-checks.png) ·
[PR #39 bloqueado por falta de aprobación](32-proteccion-main-revision-requerida.png)

### Validación de Dependabot

GitHub registró ejecuciones de actualización de versiones para
`pom.xml` y mostró los PR #30 y #18 entre los afectados. Las
ejecuciones visibles terminaron con el mensaje de que Dependabot
no puede abrir más pull requests. La configuración de Maven fija
un máximo de cinco PR de actualización abiertos.

[Historial de ejecuciones de Dependabot para Maven](22-dependabot-ejecucion.png) ·
[PR #30 referenciado por Dependabot](https://github.com/f-magdiel/spring-petclinic/pull/30)

Persona 1 confirmó el envío a Persona 3 de los enlaces al SBOM, el
reporte de licencias, el resultado de Grype y el VEX para la priorización.

## Construcción de la imagen de contenedor

**Entregable.** [`infra/Dockerfile`](../infra/Dockerfile) construye la
imagen de ejecución a partir de `eclipse-temurin:17-jre-noble`, fijada por
el digest de su índice multiplataforma. La imagen crea el usuario de
sistema `10001` sin shell de inicio, copia el JAR como propiedad de root
para que el proceso no pueda modificarlo y declara un `HEALTHCHECK` contra
`/actuator/health`. [`infra/Dockerfile.dockerignore`](../infra/Dockerfile.dockerignore)
limita el contexto de construcción al JAR.

**Pipeline.** El job `sca` publica como artefacto `petclinic-jar` el mismo
JAR que empaquetó, probó sin clustering y escaneó con Grype. El job
`build` depende de `secretos`, `sast` y `sca`, construye `petclinic:ci` con
ese JAR, falla si la imagen se ejecuta como root y publica la imagen como
artefacto `petclinic-image` para los jobs `iac` y `dast`. Así el SBOM y el
VEX describen el binario que contiene la imagen.

**Verificación local.** El contenedor arrancó con
`uid=10001(petclinic)`, `/actuator/health` respondió `UP`, `/` y `/owners`
respondieron 200 y Docker marcó el healthcheck como `healthy`. Un intento
de modificar `/app/app.jar` desde el contenedor terminó en
`Permission denied`.

**Resultado observado.** En la corrida DevSecOps #69 del PR #34 hacia
`develop`, `secretos`, `sast` y `sca` pasaron y `build` terminó en verde en
22 segundos. La corrida publicó `petclinic-image` (152 MB) y
`petclinic-jar` (57.2 MB) junto con `sbom.cdx.json` y `license-report`. El
paso de verificación registró `Usuario de la imagen: 10001:10001`.

[Diagrama de jobs y artefactos de la corrida #69](23-build-imagen-artefactos.png) ·
[Verificación de usuario no root en el job `build`](24-build-usuario-no-root.png) ·
[Corrida #69](https://github.com/f-magdiel/spring-petclinic/actions/runs/46307133311) ·
[PR #34](https://github.com/f-magdiel/spring-petclinic/pull/34)

## DAST con ZAP baseline

**Entregable.** El job `dast` depende de `build`. Carga la imagen
`petclinic:ci`, la levanta en una red de Docker aislada, espera a que
`/actuator/health` responda y ejecuta ZAP baseline 2.17.1, fijado por
digest, contra esa instancia propia. Las reglas están en
[`.zap/rules.tsv`](../.zap/rules.tsv) y el job publica los reportes HTML,
JSON y Markdown como artefacto `zap-baseline`, además del resumen en la
corrida.

**Reglas.** `FAIL` cubre hallazgos graves que hoy no existen en PetClinic,
como cookies sin HttpOnly, configuración CORS abierta, librerías JS
vulnerables o divulgación de código, hashes o datos personales. `WARN`
cubre los hallazgos presentes y trazados al modelo de amenazas: cabeceras
de seguridad ausentes, falta de token CSRF (T4) y los errores de `/oups`
(T9), además de las reglas que dependen del entorno, como TLS y cookies
`Secure` (T2 y T8). `IGNORE` se limita a dos reglas informativas con su
motivo. ZAP se ejecuta con `-I`: los `WARN` no fallan el job y cualquier
`FAIL` lo termina con código 1.

**Resultado observado.** En la corrida DevSecOps #73 del PR #35, los cinco
jobs terminaron en verde y `dast` tardó 1 minuto y 17 segundos. ZAP
reportó 0 alertas High, 3 Medium, 7 Low y 3 informativas, sin ningún
`FAIL`.

**Prueba del gate.** Para comprobar el bloqueo se subió al PR un commit
temporal que cambiaba la regla 10021 (X-Content-Type-Options) de `WARN` a
`FAIL`. En esa corrida `dast` falló con `FAIL-NEW: 1` y
`Process completed with exit code 1`. El commit se revirtió y la corrida
siguiente volvió a verde.

[Pipeline completo en verde](25-dast-pipeline-verde.png) ·
[Resumen de alertas de ZAP](26-dast-resumen-zap.png) ·
[Bloqueo de `dast` con la regla 10021 en FAIL](27-dast-gate-bloqueo.png) ·
[Corrida #73 en verde](https://github.com/f-magdiel/spring-petclinic/actions/runs/46309529352) ·
[Job `dast` bloqueado](https://github.com/f-magdiel/spring-petclinic/actions/runs/46309131240/job/141491978593) ·
[PR #35](https://github.com/f-magdiel/spring-petclinic/pull/35)

## Reporte y bloqueo de Gitleaks

**Entregable.** El job `secretos` escribe `gitleaks.json` con los valores
ocultos por `--redact` y lo publica como artefacto `gitleaks-report`,
también cuando el escaneo encuentra un secreto. El código de salida de
Gitleaks sigue decidiendo el resultado del job.

**Resultado observado.** En la corrida DevSecOps del PR #36 los cinco jobs
terminaron en verde. La corrida publicó `gitleaks-report` (145 bytes, sin
hallazgos) junto con los demás reportes.

**Prueba del gate.** Se subió al PR un commit temporal con un archivo de
propiedades que contenía una clave de API **falsa**. En la corrida #76,
Gitleaks escaneó 1019 commits, reportó `leaks found: 1` y terminó con
código 1. `secretos` falló y `build` y `dast` no se ejecutaron porque
dependen de los tres controles iniciales. Como Gitleaks revisa todo el
historial, el commit de prueba se eliminó de la rama del PR con un force
push en lugar de revertirlo. Así el valor falso no llega a `develop` ni a
`main`.

[Artefacto `gitleaks-report`](28-secretos-reporte-artefacto.png) ·
[Corrida #76 bloqueada por `secretos`](29-secretos-gate-bloqueo.png) ·
[Log de Gitleaks con el hallazgo](30-secretos-log-bloqueo.png) ·
[Corrida en verde](https://github.com/f-magdiel/spring-petclinic/actions/runs/46311719546) ·
[Corrida #76 bloqueada](https://github.com/f-magdiel/spring-petclinic/actions/runs/46312139338) ·
[PR #36](https://github.com/f-magdiel/spring-petclinic/pull/36)

## ZAP full scan local

**Alcance.** El full scan se ejecutó en local contra la instancia propia:
la imagen `infra/Dockerfile` en una red de Docker aislada, sin exponer el
servicio fuera del equipo. A diferencia del baseline del pipeline, incluye
el escaneo activo (inyección SQL, XSS, path traversal, SSRF, Log4Shell,
Spring4Shell, entre otras). Se usaron la misma imagen de ZAP 2.17.1 fijada
por digest y las mismas reglas de [`.zap/rules.tsv`](../.zap/rules.tsv).

```bash
./mvnw -DskipTests package
docker build -f infra/Dockerfile -t petclinic:local .
docker network create dast
docker run -d --name petclinic-dast --network dast petclinic:local
mkdir -p zap && chmod 777 zap && cp .zap/rules.tsv zap/
docker run --rm --shm-size=2g --network dast -v "$PWD/zap:/zap/wrk:rw" \
  ghcr.io/zaproxy/zaproxy@sha256:d0fa70b1d435b883ed66ab97f8b50a5406dc75e9fbaeef80a8884293c8f9437c \
  zap-full-scan.py -t http://petclinic-dast:8080 -c rules.tsv -m 3 -T 45 \
  -z "-config scanner.threadPerHost=2" \
  -r zap-full-scan.html -J zap-full-scan.json -w zap-full-scan.md
```

**API scan.** No aplica: PetClinic no expone una especificación OpenAPI.
`/v3/api-docs`, `/v2/api-docs`, `/openapi.json` y `/swagger-ui.html`
responden 404.

**Ejecución.** El primer intento terminó con código 3: la regla de XSS
basado en DOM (40026) abre Firefox dentro del contenedor y, con la memoria
compartida por defecto de Docker (64 MB), el navegador dejó de responder y
ZAP se detuvo. El segundo intento usó `--shm-size=2g` y dos hilos por host,
conservó todas las reglas y terminó con código 2, que en ZAP significa
avisos sin fallos.

**Resultado observado.** 0 alertas High, 5 Medium, 7 Low y 4 informativas.
Ninguna regla `FAIL` se activó y 133 reglas pasaron, entre ellas las de
inyección SQL (40018 a 40022 y 40027), XSS reflejado, persistente y basado
en DOM (40012, 40014, 40016, 40017 y 40026), path traversal (6), inclusión
remota de archivos (7), SSRF (40046), Log4Shell (40043) y Spring4Shell
(40045).

[Resumen del full scan](31-dast-full-scan-resumen.png) ·
[Reporte HTML](dast/zap-full-scan.html) ·
[Reporte JSON](dast/zap-full-scan.json) ·
[Reporte Markdown](dast/zap-full-scan.md)

## Análisis de cinco hallazgos DAST para la entrega final

| Hallazgo | Clasificación | Análisis y evidencia |
|---|---|---|
| Falta de token anti-CSRF (10202 pasiva y 20012 activa, Medium) | Verdadero positivo | El formulario `add-owner-form` de `/owners/new` se envía por POST sin token, y la regla activa confirmó que el servidor acepta el envío. Lo mismo aplica a los formularios de edición de dueños, mascotas y visitas. Una página externa podría hacer que el navegador del personal cree o modifique registros. Corresponde a la amenaza T4 y al requisito ASVS #6 (V4.2.2). La mitigación es Spring Security con protección CSRF y SameSite en la cookie. Queda abierto y documentado como `WARN` hasta incorporar autenticación. |
| CSP no configurada (10038, Medium) | Verdadero positivo | Ninguna respuesta HTML envía `Content-Security-Policy`. Sin CSP, si apareciera un XSS no habría una segunda barrera que limite qué scripts se ejecutan. El riesgo actual es bajo: Thymeleaf escapa la salida y las reglas activas de XSS (40012, 40014, 40016, 40017 y 40026) no encontraron explotación. La mitigación es definir una CSP restrictiva (`default-src 'self'`). |
| Falta de protección contra clickjacking (10020, Medium) | Verdadero positivo | Las páginas no envían `X-Frame-Options` ni `frame-ancestors`. Un sitio externo podría cargar PetClinic en un iframe invisible y engañar al usuario para que pulse botones de los formularios. La mitigación es `X-Frame-Options: DENY` o `frame-ancestors 'none'` en la CSP. Se agrupa con 10021, 10063 y 90004 como cabeceras de seguridad ausentes, candidatas a remediación. |
| Fuga de información de Spring Actuator (40042, Medium) | Falso positivo en cuanto al riesgo | ZAP detectó que `/actuator/health` responde. La respuesta solo contiene `{"groups":["liveness","readiness"],"status":"UP"}`, sin detalles de componentes. La exposición es intencional: la usan el `HEALTHCHECK` de la imagen y el job `dast`. La prueba confirma que la corrección del PR #2 se mantiene: solo `health` e `info` están expuestos, y `/actuator/env`, `/actuator/heapdump` y `/actuator/beans` responden 404 (amenaza T10). |
| Divulgación de errores en `/oups` (10023 y 90022, Low) | Verdadero positivo de bajo impacto | `/oups` es una ruta de demostración que lanza una excepción a propósito y responde 500. La página HTML solo muestra "Something happened... An internal server error occurred." y la respuesta JSON contiene `timestamp`, `status`, `error` y `path`, sin traza ni clase de excepción. Confirma que la mitigación de la amenaza T9 funciona. Para producción se recomienda retirar la ruta. |

El hallazgo 10031 (atributo HTML controlado por el usuario en la búsqueda
por apellido) es informativo: ZAP señala que el parámetro `lastName` se
refleja en el valor del campo, pero las reglas activas de XSS no lograron
inyectar código porque Thymeleaf escapa el valor. Se clasifica como falso
positivo y queda como caso del plan de pentest.
