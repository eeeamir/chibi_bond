const test = require('node:test');
const assert = require('node:assert/strict');
const privado = require('../../../tools/verificar-publicacion.cjs');
test('El control de publicación distingue plantillas de archivos privados',()=>{
  for(const path of ['.env','deploy/.env.local','local/privada.pem','db.dump','target/classes/app.js','datos.har','a/cuentas-demo.json','prod.env']) assert.equal(privado(path),true,path);
  for(const path of ['.env.example','deploy/azure/remoto.env.example','src/main/resources/application.properties']) assert.equal(privado(path),false,path);
});
