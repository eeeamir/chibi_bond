# ChibiBond en Windows

Extrae el ZIP en una carpeta nueva y abre PowerShell en la carpeta que contiene pom.xml. Usa JDK 17, Maven y Docker Desktop con contenedores Linux. Comprueba que java, mvn y docker estén en el PATH. La primera descarga de dependencias o de la imagen postgres:16 requiere conexión.

## Primera ejecución

Para una base local nueva con cuentas ficticias, ejecuta lo siguiente.

    .\Iniciar-ChibiBond.ps1 -CuentasPrueba

El script genera un .env privado solo si falta. Si ya existe, comprueba que tenga las nuevas variables y conserva tus claves. Docker crea el contenedor chibibond-postgres y prepara el esquema hasta la migración 027 solo cuando inicializa un volumen vacío. El rol técnico chibibond_app se crea sin acceso directo en esta instalación local. El perfil de desarrollo conecta como postgres.

Abre http://127.0.0.1:8080/ cuando Spring Boot termine de arrancar. Las cuentas TS-001, PS-014 y CM-001 usan la clave CHIBIBOND_DEMO_PASSWORD del archivo .env al crearse. Las contraseñas existentes se conservan. El modo de prueba muestra los códigos de verificación en pantalla. Usa únicamente datos ficticios.

Para arrancar sin habilitar la creación de cuentas y los códigos de prueba, ejecuta .\Iniciar-ChibiBond.ps1 con los valores predeterminados. Para detener la aplicación usa Ctrl+C y luego docker compose stop. No compartas .env ni lo subas a Git.

## Si ya tienes una instalación

1. Conserva la carpeta anterior y su .env. Revisa docker ps -a y docker volume ls. Si el puerto 5432 está ocupado por la instalación anterior, detén su servicio desde su propia carpeta con docker compose stop postgres. No elimines contenedores ni volúmenes.
2. La nueva instalación usa un volumen independiente llamado chibibond_pgdata. No copia datos de otros volúmenes ni modifica sus credenciales. Puedes volver al entorno anterior deteniendo el nuevo y arrancando el anterior desde su carpeta.
3. Para conservar registros en la nueva base, crea primero un respaldo privado con pg_dump -Fc en el servidor de origen. Usa pg_restore --list para verificar su contenido y ensaya la restauración en una base aislada y vacía. No restaures encima del esquema inicializado automáticamente. Comprueba la versión, propietarios, permisos, comentarios de migración y cantidades de registros antes de cambiar la conexión. Los scripts históricos no se deben repetir sobre una base existente.
4. Si conservas una base externa, configura CHIBIBOND_DB_URL, CHIBIBOND_DB_USERNAME y CHIBIBOND_DB_PASSWORD en el entorno de la terminal y ejecuta mvn spring-boot:run sin el iniciador local. Ajusta también las variables de correo y citas según las plantillas. Vuelve a iniciar sesión porque la clave del navegador ha cambiado.

## Despliegues

El paquete actualiza las plantillas y los identificadores del código. No cambia recursos de Azure, nombres DNS, secretos del servidor ni repositorios remotos. Los informes históricos usan nombres normalizados y direcciones de ejemplo. Consulta el historial original para verificar identificadores y hashes anteriores. Antes de publicar, configura los destinos reales y revisa los nombres de roles, servicios, rutas, certificados y copias de seguridad.

## Pruebas de integración en Windows

Desde la raíz del proyecto, ejecuta el script en un proceso independiente de PowerShell para aislar las variables de prueba.

    powershell -NoProfile -File .\Verificar-Postgres.ps1

El script inicia PostgreSQL 16 en un contenedor temporal con un puerto libre de 127.0.0.1. Carga las migraciones de integración y ejecuta Maven con el perfil e2e. Al terminar, detiene el contenedor temporal. La base de demostración queda intacta.

Consulta el resultado en verificacion-pg.log y los informes de target/surefire-reports y target/failsafe-reports. No publiques los informes ni el archivo .env. Para verificar la interfaz y los archivos preparados en Git, ejecuta también estos comandos.

    node --test src/test/scripts/*.cjs
    node tools/verificar-publicacion.cjs
