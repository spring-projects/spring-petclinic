# Despliegue Blue-Green de Spring PetClinic en Kubernetes (kind + Argo Rollouts)

Corresponde a la **Fase 4** de la propuesta (Cap. IV, Tabla 7): *"Despliegue y
rollback manual funcionando"*, y a la recomendación **R1** (Cap. V). Rol: DevOps Engineer.

## Idea en una frase

Hay dos versiones de la app vivas a la vez: la **activa** (la usan los usuarios) y la
**preview** (la nueva, en prueba). Solo cuando la nueva pasa el análisis se le pasa
el tráfico. Si algo sale mal, se vuelve a la anterior al instante.

```
                      ┌────────────────────── Clúster kind (dentro de Docker) ──────────────────────┐
usuarios ─► :8080 ─►  │ Service petclinic-active  ─► 2 pods versión estable ─┐                      │
probador ─► :8081 ─►  │ Service petclinic-preview ─► 2 pods versión nueva  ──┼─► PostgreSQL (PVC)   │
                      │        ▲ Argo Rollouts decide a qué pods apunta cada Service                │
                      │        └ Análisis previo: smoke tests + k6 (mismo tráfico a ambas) ─► PVC k6 │
                      └──────────────────────────────────────────────────────────────────────────────┘
   registro local localhost:5001  ─► imágenes fijadas por digest (sha256)
```

## Componentes

| Pieza | Archivo | Para qué |
|---|---|---|
| Clúster kind | `kind-cluster.yaml` | Kubernetes dentro de Docker. Expone 8080 (active) y 8081 (preview) |
| Registro local | `bg.sh` (contenedor `kind-registry`) | Guarda las imágenes para fijarlas por **digest** |
| PostgreSQL + PVC | `manifests/10-postgres.yaml` | Base compartida por ambas versiones. El PVC guarda los datos en un disco que no se borra |
| Inicialización de la BD | `manifests/15-db-init.yaml` | Job que crea el esquema y los datos de ejemplo **una sola vez** |
| Services | `manifests/20-services.yaml` | `petclinic-active` y `petclinic-preview` |
| Análisis previo | `manifests/30-analysis-template.yaml` | Smoke tests + k6 en la ventana. **Aquí se conecta el analizador AIOps** |
| Rollout | `manifests/40-rollout.yaml` | Blue-green, 2 réplicas, promoción manual, versión anterior viva 10 min |
| Resultados k6 | `manifests/50-k6.yaml` | PVC donde k6 guarda cada solicitud |
| Script | `bg.sh` | Todos los comandos |
| Carga | `k6/load.js` | Mismo tráfico a active y preview, con flujo funcional (registrar visita) |
| Pipeline | `.github/workflows/bluegreen-k8s.yml` | Todo el flujo automático en GitHub Actions |

## Requisitos (Mac)

Docker (OrbStack o Docker Desktop) y:

```bash
brew install kind kubectl argoproj/tap/kubectl-argo-rollouts
```

Puertos libres: 8080, 8081 y 5001.

## Uso

Desde la raíz del repo:

| Comando | Qué hace |
|---|---|
| `k8s/bluegreen/bg.sh up` | Registro + clúster + Argo Rollouts + primera versión |
| `k8s/bluegreen/bg.sh deploy [versión] [--window 10m] [--rate 5] [--warmup 2m] [--fault tipo]` | Borra las visitas de k6 y despliega en PREVIEW. `--rate` son las iteraciones/s por versión, `--warmup` es el calentamiento que no se guarda (`0s` lo omite) y `FAULT` es opcional (`latency`, `slow-query`, `visit-write`, `heap-leak`) |
| `k8s/bluegreen/bg.sh promote` | Pasa a los usuarios a la versión PREVIEW |
| `k8s/bluegreen/bg.sh abort` | Descarta la PREVIEW. Los usuarios no se enteran |
| `k8s/bluegreen/bg.sh rollback` | Vuelve a la versión anterior después de promover |
| `k8s/bluegreen/bg.sh status` | Árbol del Rollout: versión activa, preview, análisis |
| `k8s/bluegreen/bg.sh history` | Registro de cada despliegue (trazabilidad) |
| `k8s/bluegreen/bg.sh results` | Copia los JSON de k6 del clúster a `k6/results/` |
| `k8s/bluegreen/bg.sh traffic` | Una petición cada 0.5 s: código HTTP y versión que respondió |
| `k8s/bluegreen/bg.sh load [seg] [rate]` | k6 manual desde la máquina contra active y preview |
| `k8s/bluegreen/bg.sh clean` | Borra solo las visitas creadas por k6. `deploy` ya lo hace; no usarlo durante una corrida |
| `k8s/bluegreen/bg.sh down` | Borra el clúster y el registro |

`FAULT` vacío mantiene la aplicación sana. La versión desplegada y la falla quedan en
`records/deployments.jsonl`. La caída de PostgreSQL se prueba aparte escalando el StatefulSet
durante la ventana y restaurándolo después.

Panel visual de Argo (opcional): `kubectl argo rollouts dashboard` → http://localhost:3100

## Flujo de un despliegue

1. `deploy` construye la imagen, la sube al registro local y la referencia por **digest**
   (`localhost:5001/petclinic@sha256:...`). El commit y la imagen quedan como anotaciones del pod.
2. Argo crea 2 pods nuevos y los conecta a **preview**. Los usuarios siguen en active.
3. **Análisis previo** (`prePromotionAnalysis`), dos verificaciones en paralelo:
   - **smoke-tests**: `/actuator/health`, `/`, `/vets.html`, `/owners?lastName=`, `/owners/1`, `/owners/find` deben dar 200.
   - **k6-window**: primero calienta ambas versiones (2 min por defecto) con otra ejecución de
     k6 que no se guarda ni se evalúa. Luego, durante la ventana (10 min por defecto, como
     dice la propuesta), envía 5 iteraciones/s **a cada versión** (`--rate`). El 10 % registra una visita y comprueba que aparece
     en la ficha del dueño. Falla si preview supera 1 % de errores o de checks fallidos.
     Cada solicitud se guarda en el PVC `k6-results`.
   - Si una falla → Argo **aborta** y detiene la otra. Active no cambia.
   - Si pasan → el Rollout queda en pausa esperando `promote`.
4. `promote` → Argo cambia el Service active a los pods nuevos (sin corte).
5. La versión anterior queda viva 10 min: `rollback` es inmediato.
6. Cada acción (`up`, `deploy`, `promote`, `abort`, `rollback`) se guarda en
   `records/deployments.jsonl`.

## Trazabilidad (Cap. IV, 4.8)

Cada línea de `records/deployments.jsonl` contiene: fecha, acción, resultado, versión, commit,
imagen por digest, hash de la versión estable y de la preview, versión activa, ventana,
carga (`rate` y `load_profile`, p. ej. `r5`), calentamiento, AnalysisRun y su resultado, y escenario de k6. Los JSON de k6 se nombran
`<fecha>_<versión>_preview-<hash>_stable-<hash>.json.gz`, así se sabe qué versiones se compararon.

## Cambios de ingeniería base (R1)

| R1 pide | Hecho |
|---|---|
| Fijar la imagen por digest y vincularla al commit | Registro local + `@sha256:...` + anotación `petclinic/commit` |
| Almacenamiento persistente para PostgreSQL | StatefulSet con PVC |
| Evaluar más de una réplica | 2 réplicas por versión |
| Restringir Actuator | Solo `health`, `info`, `prometheus` (`/actuator/env` y `/actuator/beans` dan 404) |

**Hallazgo:** al pasar a 2 réplicas, ambas ejecutaban los scripts de datos de ejemplo al
arrancar y chocaban (`duplicate key value violates unique constraint "unique_owner_pet_name"`).
La réplica afectada quedaba en reinicio permanente. Solución: la base se inicializa una sola
vez con el Job `petclinic-db-init` y la app arranca con `SPRING_SQL_INIT_MODE=never`.
Separar la inicialización de la base del despliegue de la app es lo que recomienda 4.8.

## Dónde entra la IA (otro equipo)

En el paso 3. El equipo del analizador agrega una tercera métrica `web` al
`AnalysisTemplate` que consulta su API y aprueba si el puntaje es ≥ 75 (ejemplo comentado en
`30-analysis-template.yaml`). Lo que este despliegue ya les entrega:

- Args del análisis: `stable-hash`, `preview-hash`, `preview-version`, `window`, `rate`, `warmup`.
  `fault` no se pasa al análisis: revelaría la respuesta al analizador.
- Etiqueta `version` y `rollouts-pod-template-hash` en cada pod para separar las versiones.
- PVC `k6-results` con cada solicitud (`target`, `version`, `route`, `status`, latencia),
  para la prueba de Mann-Whitney.
- `/actuator/info` con la versión desplegada.

- `/actuator/prometheus` con métricas por versión (Prometheus, Grafana y Loki en
  `k8s/observability/`).

## Pruebas realizadas (24/11/2026, Mac con OrbStack)

| Prueba | Resultado |
|---|---|
| `up` desde cero con 2 réplicas | OK, 0 reinicios |
| `deploy v2 --window 2m` | smoke-tests ✔ y k6-window ✔: 1327 solicitudes, 0 % errores, 1202/1202 checks (incluye registro de visitas) |
| Tráfico continuo durante deploy, promote, rollback y versión rota | 340 peticiones, **0 errores** |
| Versión con error en `/vets.html` (`v3-roto`) | smoke-tests ✖ → aborto en **17 s** sin esperar la ventana; usuarios siguieron en v1 |
| Actuator | `health` 200, `info` 200, `env` 404, `beans` 404 |

## Demo para el video

Terminal 1: `k8s/bluegreen/bg.sh traffic`

Terminal 2:
```bash
k8s/bluegreen/bg.sh up
k8s/bluegreen/bg.sh deploy v2 --window 2m
k8s/bluegreen/bg.sh status
k8s/bluegreen/bg.sh promote
k8s/bluegreen/bg.sh rollback
k8s/bluegreen/bg.sh history
```

## Fallas controladas (tarea 2)

`bg.sh deploy <versión> --fault <tipo>` activa una falla solo en la nueva versión PREVIEW.
Valores: `latency`, `slow-query`, `visit-write` y `heap-leak`. Sin `--fault`, la app registra
`FAULT=none`. `/oups` conserva su excepción intencional y no recibe inyección de fallas.

```bash
k8s/bluegreen/bg.sh deploy demo-latency --window 2m --fault latency
k8s/bluegreen/bg.sh deploy demo-query --window 2m --fault slow-query
k8s/bluegreen/bg.sh deploy demo-visits --window 2m --fault visit-write
k8s/bluegreen/bg.sh deploy demo-heap --window 2m --fault heap-leak
```

Mientras corre el análisis, consulta `bg.sh status`, Grafana y los logs del pod PREVIEW.
`slow-query` ejecuta `pg_sleep(0.5)` dentro de la búsqueda transaccional de dueños. k6 usa
la misma carga y mezcla que en una versión sana, para que se compare la falla y no el tráfico.
Por eso, con la carga por defecto se espera más latencia, pero no un pool saturado.
`visit-write` falla el 30 % de los
registros válidos. `heap-leak` conserva 128 KiB por solicitud a `/vets.html`: con 5
iteraciones/s son unos 34 MiB por pod en 12 min (2 de calentamiento y 10 de ventana). No usarla
con `--rate 10` o más sin probarla antes, porque podría agotar el heap. `latency` agrega
40 % del tiempo de procesamiento de cada solicitud. `FAULT_VISIT_FAILURE_PERCENT` se ajusta
en el manifiesto.

La caída de PostgreSQL se provoca fuera de la app y requiere un clúster activo:

```bash
kubectl --context kind-petclinic -n petclinic scale statefulset/petclinic-db --replicas=0
# Ver errores de conexión en la aplicación
kubectl --context kind-petclinic -n petclinic scale statefulset/petclinic-db --replicas=1
```

Comprueba que `/oups` responde con su error esperado y que los errores aparecen en logs,
sin atribuirlos a una falla inyectada:

```bash
curl -i http://localhost:8080/oups
```

Al terminar, `bg.sh abort` descarta PREVIEW; si se promovió, usa `bg.sh rollback`.

Versión defectuosa: agregar `if (true) throw new RuntimeException("bug");` al inicio de
`VetController.showVetList`, correr `k8s/bluegreen/bg.sh deploy v3-roto` (el análisis la
rechaza) y deshacer con `git checkout -- src`.

## Diferencias con la propuesta

- Clúster local con kind en lugar de un clúster real: mismo Kubernetes, sin VM ni costo.
- Registro de imágenes local (`localhost:5001`) en lugar de uno público.
- El análisis usa smoke tests y límites básicos de k6 hasta que el analizador AIOps esté listo.
- La base se inicializa con un Job y no desde la app (ver hallazgo).
- En GitHub Actions la ventana es de 1 min para que el pipeline no tarde demasiado.
