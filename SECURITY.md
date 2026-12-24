# Seguridad de ChibiBond

## Comunicar una incidencia

Usa [Report a vulnerability](https://github.com/eeeamir/chibi_bond/security/advisories/new) si está disponible. Si el formulario privado está deshabilitado, solicita al responsable del repositorio un canal privado sin describir el incidente públicamente.

Indica la versión, el rol afectado, el comportamiento esperado y el observado con datos ficticios. Omite credenciales, documentos de identidad, información de menores, expedientes, respaldos y registros sin depurar. Si se expuso una credencial, revócala o rótala de inmediato.

## Mantenimiento

Las correcciones se preparan contra `main`. Para un despliegue identifica el commit, el resultado de las pruebas y la suma SHA-256 del JAR. Sigue la [lista de puesta en producción](deploy/azure/PRODUCCION.md) antes de permitir acceso externo.
