# Política de seguridad

Este repositorio es un fork académico de Spring PetClinic usado en el proyecto de desarrollo seguro de la Universidad Galileo. El equipo mantiene el pipeline DevSecOps, la configuración de despliegue y la documentación de seguridad de este fork.

## Versiones con soporte

| Rama | Soporte |
| --- | --- |
| `main` | Sí: es la versión que se despliega y se evalúa |
| Otras ramas | No: son ramas de trabajo |

## Cómo reportar una vulnerabilidad

**No abras un issue público.** Usa el reporte privado de GitHub:

1. Entra a la pestaña **Security** del repositorio.
2. Pulsa **Report a vulnerability**.
3. Incluye:
   - Qué componente afecta (código, `infra/`, `k8s/`, `docker-compose.yml` o el pipeline).
   - Los pasos para reproducirla contra una instancia propia, nunca contra sistemas de terceros.
   - El impacto que observaste.
   - Una propuesta de corrección, si la tienes.

Si la vulnerabilidad está en el código original de Spring PetClinic y no en los cambios de este fork, repórtala también al proyecto original: [spring-projects/spring-petclinic](https://github.com/spring-projects/spring-petclinic).

## Qué esperar

| Etapa | Plazo |
| --- | --- |
| Acuse de recibo | 3 días hábiles |
| Evaluación inicial y prioridad | 7 días hábiles |
| Corrección o decisión documentada | Según la prioridad: P1 antes de integrar el siguiente PR, P2 en la semana, P3 y P4 con la siguiente actualización |

Las prioridades P1 a P4 se asignan con el mismo método de la [priorización de hallazgos SCA](security/sbom/priorizacion-sca.md): CVSS, EPSS, catálogo KEV y alcanzabilidad.

## Respuesta a incidentes

Cuando se confirma una vulnerabilidad o un incidente, por ejemplo un secreto expuesto, una dependencia explotada o una acción de GitHub comprometida, el equipo sigue estos pasos:

1. **Detectar y registrar.** Un integrante abre un aviso de seguridad privado con lo observado. Las fuentes habituales son las alertas de Dependabot, Code scanning, los reportes del pipeline y los reportes externos.
2. **Contener.** Según el caso:
   - Revocar y rotar las credenciales afectadas en los secretos del CI.
   - Revertir el commit o la versión de la dependencia.
   - Deshabilitar el workflow comprometido.
   - Detener la instancia expuesta.
3. **Corregir.** La corrección entra por pull request y pasa todos los checks obligatorios de `main` (`secretos`, `sast`, `sca`, `build`, `dast` y los builds de Maven y Gradle). Si no hay corrección disponible y la vulnerabilidad no es alcanzable, se documenta con VEX.
4. **Comunicar.** Se publica un aviso de seguridad (GitHub Security Advisory) con el impacto, las versiones afectadas y la corrección, y se reconoce a quien lo reportó.
5. **Aprender.** Se actualiza el [modelo de amenazas](security/threat-model/amenazas.md) y, si hace falta, se añade una regla al pipeline para evitar que el problema vuelva a ocurrir.

## Pruebas de seguridad

Las pruebas se hacen solo contra instancias propias, según las reglas del [plan de pentest](pentest-plan.md).
