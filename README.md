# SENNIAF Match

Prototipo académico para estudiar la compatibilidad entre expedientes infantiles y familiares y dar seguimiento a una vinculación. El Comité revisa la evidencia, documenta sus decisiones y mantiene el historial del caso.

**Usar exclusivamente datos ficticios.** Este proyecto universitario no es un sistema oficial de SENNIAF. El puntaje orienta la revisión humana y no determina una adopción.

[Seguridad](SECURITY.md) · [Guía de pruebas](docs/INFORME_Y_GUIA_PRUEBAS_SPRINT10.md) · [Motor de compatibilidad](docs/MATRIZ_COMPATIBILIDAD_SPRINT9.md) · [Base de datos](README-BASE-DATOS.md) · [Operación en Azure](deploy/azure/README.md)

## Recorrido de un caso

| Participante | Acciones principales |
| --- | --- |
| Trabajo social | Registra expedientes, actualiza los casos a su cargo y solicita cambios de disponibilidad. |
| Psicología | Consulta casos asignados y conserva versiones de las evaluaciones y del acompañamiento. |
| Comité | Revisa la compatibilidad, justifica decisiones, ajusta ponderaciones y gestiona vinculaciones, cierres y solicitudes de reincorporación. |
| Familia | Completa entrevistas y reevaluaciones, responde a propuestas y consulta el progreso de su vinculación. |

Una propuesta aceptada abre la etapa de acompañamiento. El Comité confirma la autorización y el servidor registra el inicio de convivencia en la misma actuación. Las fichas históricas pueden conservar una autorización sin fecha de inicio. Las citas, los seguimientos profesionales y las visitas domiciliarias documentan el proceso. Una interrupción, su revisión y el cierre son eventos distintos.

### Cómo se interpreta la compatibilidad

El motor combina campos estructurados y reglas de texto en español. Por ejemplo, «puedo acompañar el tratamiento» y «puedo hacerlo si recibo apoyo» expresan capacidades distintas. El análisis conserva evidencia y señala incertidumbres para su revisión. Una coincidencia textual por sí sola no constituye un diagnóstico.

- [Cobertura lingüística y límites](docs/COBERTURA_LINGUISTICA_SPRINT9.md)
- [Ponderaciones programadas y pares excluidos](docs/HU13_PROGRAMACION_Y_RECHAZOS.md)
- [Citas](docs/CITAS_SPRINT9.md) y [seguimiento temporal](docs/SEGUIMIENTO_TEMPORAL_SPRINT10.md)

## Arquitectura y seguridad

La interfaz HTML, CSS y JavaScript consume una API de Spring Boot con Java 17. Los controladores reciben las solicitudes, los servicios aplican las reglas del proceso y PostgreSQL conserva expedientes, sesiones e historial.

| Control | Implementación y alcance |
| --- | --- |
| Identidad y acceso | [SesionFiltro](src/main/java/com/senniaf/match/security/SesionFiltro.java) obtiene la identidad desde la sesión del servidor. El acceso al expediente depende del rol y la asignación. |
| Solicitudes HTTP | [ProteccionHttpFiltro](src/main/java/com/senniaf/match/security/ProteccionHttpFiltro.java) verifica el origen de escrituras de la API, limita intentos y establece CSP, protección contra marcos y restricciones de caché. |
| Configuración | El [perfil predeterminado](src/main/resources/application.properties) desactiva el registro público y los modos de demostración. Las respuestas de error omiten trazas y detalles internos. |
| Trazabilidad | Las versiones de evaluaciones y los registros de decisiones permiten reconstruir el historial sin sustituir la evidencia anterior. |

Mantén fuera de Git los archivos de entorno, credenciales, sesiones, respaldos y datos personales. Para informar de un problema de seguridad, comparte una reproducción mínima con datos sintéticos por un canal privado con el equipo. Estos controles no certifican la idoneidad para tratar datos reales.

## Ejecución local

Necesitas JDK 17, Maven y PostgreSQL 16. Puedes iniciar PostgreSQL con Docker Compose. Desde la raíz del repositorio, en Bash, crea la configuración si aún no existe.

```bash
cp -n .env.example .env
```

Edita `.env` con credenciales locales y comprueba el destino antes de continuar. Si ya tienes PostgreSQL, omite el último comando del bloque.

```bash
set -a
source .env
set +a
docker compose up -d
```

**Prepara el esquema antes de ejecutar la aplicación.** Hibernate valida las tablas al iniciar. Una base vacía requiere el esquema inicial y las migraciones. Consulta la [guía de PostgreSQL](README-BASE-DATOS.md) y el [orden de preparación de una base aislada](src/test/scripts/preparar-postgres-ci.sh) hasta 027. El script de CI crea roles de ensayo y solo se debe ejecutar en un servidor desechable. Si la base ya existe, verifica el respaldo y aplica únicamente los cambios pendientes.

```bash
mvn spring-boot:run
```

Abre [localhost:8080](http://localhost:8080/). Para acceder con cuentas ficticias, sigue la sección de cuentas de la guía de PostgreSQL.

## Pruebas y despliegue

| Comando desde la raíz | Alcance |
| --- | --- |
| `mvn test` | Pruebas de Maven sin activar el perfil de integración. |
| `node --test src/test/scripts/test_vistas_sprint9.cjs` | Progreso familiar, fechas, rechazo e interrupciones. |
| `python3 src/test/scripts/test_compatibilidad_despliegue.py` | Compatibilidad del actualizador sin conectarse a Azure. |
| `mvn -B verify -Pe2e` | Integración con PostgreSQL aislado y las variables del [flujo de CI](.github/workflows/maven.yml). |

[GitHub Actions](.github/workflows/maven.yml) prepara una base temporal y conserva el JAR y los informes. La publicación en Azure es manual. Los [resultados del Sprint 10](src/test/sprint10-pruebas/RESULTADO-SP10.md) y las [evidencias de despliegue](docs/DESPLIEGUE_CONSOLIDADO_SPRINT9.md) corresponden a versiones concretas. Consulta la ejecución de CI del commit que vayas a utilizar.
