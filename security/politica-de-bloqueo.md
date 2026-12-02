# Política de bloqueo del pipeline DevSecOps

El workflow [DevSecOps](../.github/workflows/devsecops.yml) se ejecuta en cada pull request dirigido a `develop` y `main`. Ningún control de bloqueo usa `|| true` ni `continue-on-error`: el código de salida de cada herramienta decide el resultado del job. Los reportes se publican aunque el gate falle, sin convertir el fallo en éxito.

## Orden de las etapas

1. `secretos`, `sast` y `sca` corren en paralelo.
2. `build` depende de los tres: si uno falla, no se construye la imagen.
3. `dast` depende de `build`.
4. `iac` depende de `build` y ejecuta Checkov y Trivy.

## Qué bloquea y qué solo avisa

| Check | Herramienta | Bloquea (el job falla) | Solo avisa | Reporte publicado |
| --- | --- | --- | --- | --- |
| `secretos` | Gitleaks | Cualquier secreto detectado en el historial completo de Git. | — | Artefacto `gitleaks-report` (valores ocultos con `--redact`) |
| `sast` | Semgrep | Una regla propia de severidad `ERROR` detecta un hallazgo. Hoy: exposición total de Actuator (`include=*`). | Las reglas del registro de Semgrep se ejecutan en el IDE y en local, y sus hallazgos se analizan a mano (ver "Excepciones vigentes"). | SARIF en Code scanning (categoría `semgrep`) |
| `sca` | Syft y Grype | Una vulnerabilidad `High` o `Critical` con corrección disponible en el SBOM del JAR. | Severidades menores y vulnerabilidades sin corrección: se ven en la tabla del log y en Code scanning. | Artefacto `sbom.cdx.json`; SARIF en Code scanning (categoría `grype`) |
| `sca` (licencias) | `jq` sobre el SBOM | — | Toda la clasificación de licencias es informativa: las bibliotecas sin metadatos van a `needs_review`. | Artefacto `license-report` |
| `build` | Docker | La imagen no se construye o se ejecuta como root. | — | Artefacto `petclinic-image` |
| `dast` | ZAP baseline | Una regla marcada `FAIL` en [`.zap/rules.tsv`](../.zap/rules.tsv), o la aplicación no responde en `/actuator/health`. | Las reglas `WARN`: ZAP corre con `-I` y esos avisos no fallan el job. | Artefacto `zap-baseline` (HTML, JSON y Markdown) y resumen en la corrida |
| `iac` | Checkov y Trivy | Checkov bloquea cualquier control fallido, excepto `CKV_K8S_15` y `CKV_K8S_43`, omitidos exclusivamente en el análisis de Kubernetes. Trivy bloquea vulnerabilidades `HIGH` o `CRITICAL` con corrección disponible en la imagen, considerando el VEX configurado. | Controles exceptuados de Checkov, vulnerabilidades de severidad menor y vulnerabilidades sin corrección disponible. | Artefacto `iac-reports` con reportes JSON de Checkov (Kubernetes, Dockerfile y GitHub Actions) y Trivy. |

Un error de ejecución, por ejemplo un empaquetado fallido o una herramienta que no arranca, también deja el check en rojo. Antes de decidir cómo resolverlo se revisa el primer paso fallido del job.

### Por qué estos umbrales

- **Secretos:** cualquier credencial expuesta es explotable en cuanto llega al repositorio público, sin importar su tipo. Por eso no hay umbral de severidad. Las credenciales de desarrollo conocidas (`petclinic`) se exceptúan en [`.gitleaks.toml`](../.gitleaks.toml).
- **SAST:** solo bloquean las reglas propias, escritas para un riesgo concreto de PetClinic y sin falsos positivos conocidos. Las reglas genéricas del registro mezclan lenguajes y frameworks; por ejemplo, la regla de CSRF de Django marca las plantillas Thymeleaf. Bloquear con ellas detendría PR válidos.
- **SCA:** se bloquea lo que es grave y tiene solución disponible. Una vulnerabilidad sin corrección no se resuelve actualizando, así que se trata con [priorización](sbom/priorizacion-sca.md) (CVSS, EPSS, KEV y alcanzabilidad) y, si no aplica, con VEX.
- **Licencias:** PetClinic usa Apache 2.0 y no se distribuye como producto. El reporte sirve para revisar licencias desconocidas sin detener el desarrollo.
- **Build:** una imagen que corre como root anula el endurecimiento de `infra/Dockerfile`.
- **DAST:** `FAIL` cubre hallazgos graves que hoy no existen, como cookies sin HttpOnly, CORS abierto, librerías JS vulnerables o divulgación de código, hashes o datos personales. Así detecta regresiones sin bloquear por hallazgos ya conocidos y planificados.

## Excepciones vigentes

| Excepción | Control | Justificación | Revisión |
| --- | --- | --- | --- |
| [VEX de CVE-2026-133325](sbom/vex/petclinic-tomcat.openvex.json) en Tomcat `11.0.29` | `sca` | El aviso afecta a la comunicación de clúster de Tomcat. Antes de aplicar el VEX, `sca` ejecuta `embeddedTomcatRunsWithoutClustering`, que comprueba que el motor y el host arrancan sin clustering. La imagen usa ese mismo JAR. | Retirar cuando se publique Tomcat `11.0.30`, o reevaluar si cambia la configuración. |
| Reglas `WARN` de ZAP: cabeceras de seguridad (10020, 10021, 10038, 10063, 90004) | `dast` | Hallazgos reales de bajo o medio riesgo, sin explotación demostrada: el full scan no encontró XSS. | Pasar a `FAIL` cuando se agreguen las cabeceras. |
| Regla `WARN` de ZAP: falta de token anti-CSRF (10202) | `dast` | Amenaza T4. Requiere Spring Security, que PetClinic no incluye. | Pasar a `FAIL` al incorporar autenticación. |
| Reglas `WARN` de ZAP: errores de `/oups` (10023, 90022) | `dast` | Ruta de demostración que falla a propósito. La respuesta es genérica, sin traza (amenaza T9). | Retirar la ruta en un despliegue productivo. |
| Reglas `WARN` de ZAP que dependen del entorno (10011, 10035, 10054, 2, 3) | `dast` | El pipeline levanta la aplicación sin TLS y en una red privada de Docker. | Revisar en cada reporte. |
| Hallazgos de las reglas del registro de Semgrep | `sast` | Se analizaron los cinco más relevantes: cuatro verdaderos positivos, que se corrigen o se asignan a IaC, y un falso positivo. | Analizar cada hallazgo nuevo en el registro de evidencias. |
| Imagen local sin digest | `CKV_K8S_43` | PetClinic utiliza `petclinic:local`, construida y cargada directamente en Kind. La excepción aplica exclusivamente al entorno de laboratorio. | Sustituir por una imagen fijada mediante digest al utilizar un registro de contenedores. |
| Política de descarga local | `CKV_K8S_15` | Se utiliza `imagePullPolicy: Never` para ejecutar la imagen previamente cargada en Kind, sin descargarla desde un registro. | Revisar al migrar a un entorno que utilice un registro de contenedores. |

Una excepción nueva requiere un PR con su justificación y la aprobación de otro integrante.

## Protección de la rama main

La rama `main` está protegida en GitHub. Para verificarlo: `gh api repos/f-magdiel/spring-petclinic/branches/main/protection`.

| Regla | Valor |
| --- | --- |
| Cambios solo por pull request | Sí |
| Aprobaciones requeridas | 1 |
| La rama debe estar al día con `main` | Sí |
| Checks obligatorios | `secretos`, `sast`, `sca`, `build`, `dast` (DevSecOps) y `build (17)` (builds de Maven y Gradle) |
| Force push y borrado de la rama | Bloqueados |
| Aplicación a administradores | No: un administrador puede fusionar sin cumplir las reglas |

El job `iac` está implementado y debe incorporarse a los checks obligatorios de la rama `main` cuando se complete su validación.

## Evidencia

El [registro del pipeline](../evidencia/pipeline-devsecops.md) reúne las corridas de cada control, incluida una evidencia de bloqueo real por etapa:

- **Gitleaks:** clave falsa detectada en la corrida #76.
- **Semgrep:** exposición de Actuator en el PR #1.
- **Grype:** dependencias vulnerables en los PR #3 y #16.
- **ZAP:** regla 10021 en `FAIL` en el PR #35.

También incluye las corridas posteriores a cada corrección.
