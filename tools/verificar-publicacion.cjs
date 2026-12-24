const {execFileSync} = require('node:child_process');
const {basename} = require('node:path');
function privado(path) {
  const name = basename(path).toLowerCase();
  return (name !== '.env.example' && /^\.env(?:\.|$)/.test(name))
    || /\.(env|pem|key|jks|pfx|p12|dump|backup|har|log|zip|sql\.gz)$/i.test(name)
    || /^(cuentas-demo\.json|application-local\.(properties|ya?ml))$/i.test(name)
    || /(^|\/)(target|\.ssh|\.azure|\.local-backups)\//i.test(path);
}
if (require.main === module) {
  const files = execFileSync('git',['ls-files','-z'],{encoding:'utf8'}).split('\0').filter(Boolean);
  const found = files.filter(privado);
  if (found.length) {
    console.error('Archivos privados o generados en el índice de Git',found);
    process.exitCode = 1;
  } else console.log('Rutas revisadas',files.length);
}
module.exports = privado;
