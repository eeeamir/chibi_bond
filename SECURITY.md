# Seguridad de SENNIAF Match

Este prototipo universitario se utiliza exclusivamente con datos ficticios. Evita incluir expedientes reales, información clínica, documentos de identidad o credenciales en capturas, registros, incidencias y pruebas.

## Comunicar un problema

Si GitHub ofrece **Security → Report a vulnerability**, usa ese canal privado. Si no aparece, contacta al responsable del repositorio por un canal privado acordado con el equipo. No publiques detalles sensibles en una incidencia, un comentario o una solicitud de cambios.

Incluye el commit, el rol sintético empleado, el comportamiento observado y el resultado esperado. Elimina tokens, cookies, datos personales y cabeceras de autenticación de cualquier evidencia. Si se publicó una credencial, avisa al responsable para revocarla o rotarla de inmediato. Eliminar el archivo de la versión actual no invalida la credencial.

## Controles y límites

- [Sesiones](src/main/java/com/senniaf/match/service/SesionAccesoService.java). El servidor genera tokens aleatorios de 32 bytes, conserva su hash SHA-256 y comprueba la vigencia de ocho horas y la verificación del usuario. El cierre elimina la sesión por su hash.
- [Identidad](src/main/java/com/senniaf/match/security/SesionFiltro.java). La identidad y el rol proceden de la sesión. Cada operación debe comprobar los permisos y la asignación al expediente en el servidor.
- [Protección HTTP](src/main/java/com/senniaf/match/security/ProteccionHttpFiltro.java). La API rechaza credenciales duplicadas. Se comprueba el origen de escrituras y se limita la frecuencia de autenticación por instancia. Al escalar a varias instancias hay que revisar el alcance de estos límites.
- [Perfil remoto](src/main/java/com/senniaf/match/config/SeguridadRemotaConfig.java). Verifica las restricciones de arranque y los privilegios de la cuenta técnica. La [plantilla de Nginx](deploy/azure/nginx.conf.template) limita el cuerpo de las solicitudes a 128 KiB. Verifica la configuración efectiva antes de publicar.

## Antes de integrar cambios

1. Revisa el contenido preparado con `git diff --cached`. Las exclusiones de Git no protegen archivos ya rastreados. Conserva las plantillas sin credenciales y los respaldos fuera del repositorio.
2. Ejecuta `mvn -Dtest=ProteccionSesionTest test` para probar el manejo de sesiones. Para las pruebas de integración usa solo una instancia PostgreSQL desechable, como indica el [flujo de CI](.github/workflows/maven.yml).
3. Comprueba los permisos de cada rol con datos sintéticos y confirma que las fechas y la autoría de las actuaciones proceden del servidor.
4. Revisa los cambios de dependencias, los avisos de seguridad disponibles y el contenido de los informes antes de compartirlos. La ejecución de CI no certifica la seguridad del entorno desplegado.
