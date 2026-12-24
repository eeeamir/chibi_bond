# Verificación antes de abrir ChibiBond

## GitHub

1. En Settings → Branches, protege main. Exige pull request, resolución de conversaciones y el control pruebas. Impide borrado y cambios forzados. Si hay otro responsable, exige su revisión.
2. En Settings → Code security comprueba Dependabot alerts, security updates, secret scanning, push protection, private vulnerability reporting y CodeQL. Revisa las alertas antes de publicar. La configuración de Dependabot solicita actualizaciones semanales de Maven y Actions.
3. Después de integrar, exige que la ejecución de main termine bien. Descarga jar-validado de esa ejecución y verifica la suma del JAR. Registra commit, hash y responsable.

## Ensayo temporal en GitHub Actions

Abre Actions, selecciona la ejecución del commit y revisa el paso de preproducción del trabajo pruebas. El ejecutor usa datos sintéticos de hu19_ci. Genera una copia en formato personalizado, la restaura en hu19_restore y compara el recuento de cada tabla pública. Arranca el JAR con el perfil remoto sobre la copia y comprueba la página de entrada, las cabeceras de seguridad y la respuesta 401 de la API sin sesión.

El proceso solo escucha en el equipo del ejecutor. El registro, el correo y las cuentas demo permanecen desactivados. El servicio temporal desaparece al finalizar el trabajo. Los datos, el respaldo y el registro de arranque se mantienen fuera de los artefactos. Este ensayo no cubre DNS, TLS externo, correo, almacenamiento externo ni recuperación de la VM.

## Servidor y base

1. Ensaya primero en un servidor separado con datos ficticios. Mantén el acceso público denegado. Usa PostgreSQL local con socket en /var/run/postgresql y el mismo puerto que la URL de Spring. Separa las bases, usuarios y credenciales de cada entorno.
2. Antes de reemplazar scripts existentes agrega CHIBIBOND_ENTORNO=demostracion al remoto.env de demostración. En producción usa CHIBIBOND_ENTORNO=produccion, una base exclusiva y CHIBIBOND_DB_URL=jdbc:postgresql://127.0.0.1:5432/chibibond_prod con el nombre y puerto reales. No reutilices los comandos históricos de la demo. Revisa las migraciones antes de aplicarlas.
3. Usa /etc/chibibond/remoto.env con propietario root y permisos 600. Usa una asignación por línea, sin comillas en la URL ni claves duplicadas. Mantén SPRING_PROFILES_ACTIVE=remoto, CHIBIBOND_CODIGO_DEMO=false, CHIBIBOND_DEMO_HABILITADO=false y CHIBIBOND_REGISTRO_PUBLICO=false. Configura origen HTTPS, usuario de aplicación sin privilegios administrativos y secretos exclusivos. No sobrescribas la URL desde otras fuentes.
4. Instala destino_pg.py junto a actualizar.sh y respaldo.sh en cada directorio de operación, incluidos los scripts del temporizador. Conserva verificar-compatibilidad.py junto al actualizador. Usa archivos de confianza administrados por root. Ejecuta sudo python3 /usr/local/lib/chibibond/destino_pg.py y compara puerto y base con la conexión real del servicio. Una configuración incompleta detiene los trabajos. Verifica el temporizador después de actualizar la unidad y recargar systemd.
5. Ejecuta un respaldo y comprueba su copia externa privada, cifrado, retención y alertas ante fallos. Un archivo .partial no es recuperable como respaldo aprobado. Restaura una copia en una base aislada vacía. Compara recuentos, permisos e historial y registra el tiempo de recuperación. Leer el archivo completo no sustituye esta prueba.
6. Verifica DNS, certificado y renovación, puertos externos, registros sin datos sensibles, SMTP con TLS y recepción de códigos en cuentas controladas. Ensaya los cuatro roles, el cierre de sesión y la reversión de versión. Valida el procedimiento de incidencias y las autorizaciones para tratar datos de menores antes de permitir tráfico real.

Conserva el acceso restringido si falta evidencia de cualquiera de estos pasos. No publiques secretos, informes privados ni respaldos en GitHub.
