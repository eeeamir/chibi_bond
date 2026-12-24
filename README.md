<p align="center">
  <img src="src/main/resources/static/img/chibibond.svg" alt="ChibiBond" width="310">
</p>
<p align="center"><strong>Pasito a pasito, creamos vínculos.</strong></p>

ChibiBond reúne el trabajo de las familias, los equipos profesionales y el Comité de Asignación Familiar durante el proceso de adopción. Cada participante puede consultar qué ha ocurrido, qué sigue y qué acciones le corresponden.

El motor de compatibilidad ayuda al Comité a comparar expedientes y revisar la evidencia. **El Comité toma y justifica las decisiones.** La plataforma registra el seguimiento y el resultado comunicado por la autoridad competente.

[Inicio local](INICIO-LOCAL.md) · [Base de datos](README-BASE-DATOS.md) · [Criterios de compatibilidad](docs/MATRIZ_COMPATIBILIDAD_SPRINT9.md) · [Guía de pruebas](docs/INFORME_Y_GUIA_PRUEBAS_SPRINT10.md)

## Cómo avanza un caso

| Participante | Responsabilidades |
| --- | --- |
| Trabajo Social | Registra el perfil infantil, asigna al profesional de Psicología y coordina citas y visitas. |
| Psicología | Evalúa los casos asignados, actualiza sus informes y documenta el acompañamiento. |
| Familia adoptante | Completa la entrevista, responde a las propuestas y consulta sus citas e historial. |
| Comité | Revisa la compatibilidad, documenta decisiones y gestiona autorizaciones, cierres y reincorporaciones. |

### Antes de una propuesta

El perfil infantil debe estar completo y contar con una **evaluación vigente del profesional de Psicología asignado** para entrar al motor de compatibilidad. En los expedientes anteriores que aún carecen de asignación, Trabajo Social puede completarla desde el detalle del caso.

El motor compara información estructurada y respuestas escritas en español. Por ejemplo, distingue entre poder acompañar un tratamiento y poder hacerlo si se recibe apoyo. El Comité puede revisar la evidencia y las dudas que requieren seguimiento.

### Durante la vinculación

La línea de tiempo muestra cuatro etapas. Los iconos y las huellas conectan cada paso y las etiquetas indican el estado y la fecha correspondiente.

1. **Propuesta del Comité.** La familia recibe una propuesta y puede consultarla.
2. **Respuesta familiar.** La familia acepta o rechaza la propuesta.
3. **Acompañamiento e interrelación.** Tras la aceptación, los profesionales registran el seguimiento y coordinan encuentros.
4. **Convivencia preadoptiva.** El Comité registra la autorización y el equipo documenta las visitas domiciliarias.

### Cierre y reincorporación

El historial distingue el rechazo de una propuesta, la interrupción de la convivencia y la revocación de una asignación. Tras una interrupción o revocación, el Comité revisa por separado la disponibilidad del expediente infantil y del familiar.

Al finalizar una adopción, el expediente infantil sale del motor. La familia conserva el historial del proceso y deja de tener acceso a la ficha infantil. Si desea participar de nuevo, puede solicitar su reincorporación.

## Interfaz

ChibiBond utiliza una identidad visual común en las vistas de los cuatro roles. La línea de tiempo cambia de horizontal a vertical según el espacio disponible. Durante la carga aparecen marcadores de contenido y los botones se bloquean mientras se procesa un envío. Los diálogos de confirmación atenúan el fondo y la interfaz respeta la preferencia de movimiento reducido.

La aplicación sirve la tipografía **Chillax** desde el servidor local. Para usarla desde un clon del repositorio, descarga [Chillax de Fontshare](https://www.fontshare.com/fonts/chillax) y coloca `Fonts/WEB/fonts/Chillax-Variable.woff2` en `src/main/resources/static/fonts/` antes de compilar. Git excluye el archivo de fuente. Si falta, la interfaz usa una fuente del sistema. Consulta la [licencia](docs/Chillax-FFL.txt) antes de distribuirla.

## Inicio rápido en Windows

Utiliza JDK 17, Maven y Docker Desktop con contenedores Linux. Comprueba que los puertos 5432 y 8080 estén disponibles. La primera ejecución requiere conexión para descargar dependencias y la imagen de PostgreSQL 16.

Desde PowerShell, en la carpeta que contiene `pom.xml`, ejecuta lo siguiente para iniciar un entorno con datos ficticios.

```powershell
.\Iniciar-ChibiBond.ps1 -CuentasPrueba
```

Abre [ChibiBond en tu equipo](http://127.0.0.1:8080/) cuando Spring Boot termine de arrancar. El script crea un archivo privado `.env` si todavía no existe.

| Cuenta de prueba | Identificador |
| --- | --- |
| Trabajo Social | `TS-001` |
| Psicología | `PS-014` |
| Comité | `CM-001` |
| Familia | Selecciona **Registrarse** y utiliza datos ficticios. |

Las cuentas profesionales nuevas usan la contraseña de `CHIBIBOND_DEMO_PASSWORD`. Cambiar esta variable conserva las contraseñas de las cuentas existentes. En modo de prueba, el código de verificación familiar aparece en pantalla.

Para detener la aplicación, pulsa Ctrl+C y ejecuta `docker compose stop`. Si ya tienes una base de datos local, consulta la [guía de inicio](INICIO-LOCAL.md) antes de cambiar de instalación.

## Arquitectura y seguridad

La interfaz en HTML, CSS y JavaScript consume una API de Spring Boot con Java 17. PostgreSQL conserva los expedientes, las sesiones y el historial.

- El servidor identifica al usuario mediante su sesión y comprueba los permisos por rol y asignación.
- Las contraseñas se protegen con BCrypt. El servidor guarda un resumen del token de sesión y aplica una caducidad de ocho horas.
- Las solicitudes de escritura de la API incluyen controles de origen. El servidor limita los intentos de autenticación y aplica una política de seguridad de contenido.

**Usa únicamente datos ficticios en las pruebas.** Mantén fuera de Git las credenciales, los respaldos y los informes privados. El modo de demostración es exclusivo del entorno local. Revisa la [guía de operación](deploy/azure/README.md) antes de configurar un servidor remoto.

## Pruebas

| Comando | Qué comprueba |
| --- | --- |
| `mvn test` | Reglas del proceso, acceso y servicios de Java. |
| `node --test src/test/scripts/*.cjs` | Vistas, estados, envíos repetidos y controles de publicación. |
| `python src/test/scripts/test_compatibilidad_despliegue.py` | Compatibilidad de los recursos y scripts de despliegue. |
| `powershell -NoProfile -File .\Verificar-Postgres.ps1` | Integración con PostgreSQL 16 en un contenedor temporal independiente. |
| `node tools/verificar-publicacion.cjs` | Rutas privadas o generadas incluidas en el índice de Git. |

Las pruebas de interfaz requieren Node.js y las de despliegue requieren Python 3. El [flujo de GitHub Actions](.github/workflows/maven.yml) prepara una base aislada y ejecuta la verificación de Maven con el perfil `e2e`.
