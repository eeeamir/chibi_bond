const {test} = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const context = vm.createContext({Profesionales: {icono: n=>`<svg data-icono="${n}"></svg>`, momento: ()=>"20/11/2026 · 09:00", fecha: String, fechaCivil: String, etiqueta: String}, limpiarHtml: x=>String(x??'').replaceAll('<','&lt;')});
vm.runInContext(fs.readFileSync('src/main/resources/static/vinculaciones.js','utf8'),context);
const V = vm.runInContext('Vinculaciones',context);
const fecha='2026-11-20T09:00:00-05:00';
const base={codigo:'VIN-SINTETICA',fechaCreacion:fecha,fechaRespuesta:fecha};
test('Interrupción registrada domina la etapa de convivencia aun sin autorización antigua',()=>{
 const p=V.obtenerProgreso({...base,estado:'CERRADA',interrupcionRegistrada:true,seguimientoFamiliar:{interrupcionRegistradaEl:fecha,interrupcionRol:'TRABAJADOR_SOCIAL'}});
 assert.equal(p.estado,'Vinculación cerrada');assert.equal(p.etapas[3].texto,'Interrumpida');assert.equal(p.etapas[3].clase,'interrumpido');
 assert.equal(p.etapas[3].fecha,undefined);assert.notEqual(p.etapas[3].clase,'completado');assert.match(p.etapas[3].detalle,/Trabajo Social/);
});
test('Cierre conserva estado principal incluso con revisión de interrupción pendiente',()=>{
 assert.equal(V.obtenerProgreso({...base,estado:'CERRADA',interrupcionRegistrada:true,interrupcionPendiente:true}).estado,'Vinculación cerrada');
});
test('Rechazo con fecha es rojo y no completa etapas posteriores',()=>{
 const v={...base,estado:'RECHAZADA_POR_FAMILIA',respuestaFamiliar:'RECHAZADA'};const p=V.obtenerProgreso(v);
 assert.equal(p.etapas[1].clase,'interrumpido');assert.ok(p.etapas.slice(2).every(x=>x.clase!=='completado'));
 assert.match(V.proceso(v),/interrumpido familia-etapa-rechazada/);assert.match(V.estado(v),/chip vinculacion-negativa/);
});
test('Aceptación conserva la etapa histórica y acompañamiento vigente',()=>{
 const p=V.obtenerProgreso({...base,estado:'RESPUESTA_ACEPTADA'});assert.equal(p.etapas[1].texto,'Aceptada');assert.equal(p.etapas[2].clase,'actual');
});
test('Una fecha sin resultado no inventa aceptación en un cierre histórico',()=>{
 const p=V.obtenerProgreso({...base,estado:'CERRADA'});assert.equal(p.etapas[1].texto,'Respuesta registrada');assert.notEqual(p.etapas[1].clase,'completado');
});
test('Autorización sin inicio no acredita convivencia iniciada',()=>{
 const p=V.obtenerProgreso({...base,estado:'RESPUESTA_ACEPTADA',autorizacionPreadoptiva:{registradaEl:fecha}});assert.equal(p.etapas[3].clase,'actual');assert.equal(p.etapas[3].texto,'Inicio pendiente');
});
test('Interrupción, revisión y cierre son eventos diferentes con sus fechas originales',()=>{
 const fechas=['2026-11-18T11:00:00-05:00','2026-11-19T12:00:00-05:00','2026-11-20T13:00:00-05:00'];
 const p=V.obtenerProgreso({...base,estado:'CERRADA',interrupcionRegistrada:true,seguimientoFamiliar:{interrupcionRegistradaEl:fechas[0],revisionRegistradaEl:fechas[1],cierreRegistradoEl:fechas[2]}});
 assert.deepEqual(Array.from(p.eventos.slice(-3),e=>e.fecha),fechas);assert.equal(new Set(p.eventos.slice(-3).map(e=>e.titulo)).size,3);
});
test('Un solo marcador por evento y títulos largos conservados como texto',()=>{
 const eventos=[{titulo:'Título extenso que puede ocupar más de una línea',fecha,resumen:'Detalle'},{titulo:'<b>Texto literal</b>',fecha}];const h=V.lineaTiempo(eventos);
 assert.equal((h.match(/class="vinculacion-punto"/g)||[]).length,2);assert.match(h,/&lt;b>/);assert.ok(!h.includes('vinculacion-emblema'));
});
test('Autoría familiar y fecha del hecho se muestran solo cuando constan',()=>{
 const v={...base,estado:'CERRADA',interrupcionRegistrada:true,seguimientoFamiliar:{interrupcionRol:'FAMILIA',fechaInterrupcion:'2026-11-19'}};
 const e=V.obtenerProgreso(v).etapas[3];assert.match(e.detalle,/La familia registró/);assert.equal(e.fechaHecho,'2026-11-19');
 assert.equal(V.obtenerProgreso({...base,estado:'CERRADA',interrupcionRegistrada:true}).etapas[3].fechaHecho,undefined);
});

test('Un código histórico por sí solo no acredita autorización ni inventa fechas',()=>{
 for (const id of [1,2]) {
   const v={...base,id,codigo:'VIN-'+id,estado:'CERRADA',interrupcionRegistrada:true};
   const antes=JSON.stringify(v), p=V.obtenerProgreso(v);
   assert.equal(p.etapas.length,4);
   assert.equal(p.etapas[3].texto,'Interrumpida');
   assert.equal(p.etapas[3].fecha,undefined);
   assert.ok(!p.eventos.some(e=>/autorizaci/i.test(e.titulo)));
   assert.equal(JSON.stringify(v),antes);
 }
});
test('La convivencia distingue inicio futuro, efectivo y cierre',()=>{
 const etapa=(fechaInicioConvivencia,estado='RESPUESTA_ACEPTADA')=>
   V.obtenerProgreso({...base,estado,autorizacionPreadoptiva:{registradaEl:fecha,fechaInicioConvivencia}}).etapas[3];
 assert.equal(etapa('2099-01-01').texto,'Inicio pendiente');
 assert.equal(etapa('2020-01-01').texto,'En curso');
 assert.equal(etapa('2020-01-01','CERRADA').texto,'Finalizada');
});

test('Cada etapa conserva su estado y presenta el mismo icono en ambas orientaciones', () => {
  const v = {...base, estado:'RESPUESTA_ACEPTADA'};
  const etapas = V.obtenerProgreso(v).etapas;
  const vertical = V.progresoVertical(v);
  const horizontal = V.inicioFamiliar(v,'En curso','',true,null);
  for (const html of [vertical, horizontal]) {
    const iconos = [...html.matchAll(/<svg class="cb-icono-etapa"[^>]*>(.*?)<\/svg>/g)].map(m=>m[1]);
    assert.equal(new Set(iconos).size,4);
    assert.deepEqual(iconos,html===vertical ? [...V.iconosEtapas].reverse() : [...V.iconosEtapas]);
    assert.doesNotMatch(html,/cb-corazon/);
    assert.equal((html.match(/aria-current="step"/g)||[]).length, 1);
    const orden = [...html.matchAll(/data-etapa="(\d)"/g)].map(m=>Number(m[1]));
    assert.deepEqual(orden,html === vertical ? [4,3,2,1] : [1,2,3,4]);
    for (const etapa of etapas) assert.ok(html.includes('data-paso="'+etapa.clase+'"'));
  }
  assert.match(V.indicadorEtapa({texto:'Rechazada',clase:'interrumpido'},1), /data-paso="rechazada"/);
  assert.match(V.lineaTiempo([{titulo:'Inicio',fecha}]), /data-icono="reloj"/);
});

test('El detalle avanza de abajo hacia arriba sin cambiar los datos ni el inicio familiar', () => {
  const v = {...base,estado:'RESPUESTA_ACEPTADA'};
  const progreso = V.obtenerProgreso(v);
  const original = JSON.stringify(progreso);
  const html = V.progresoVertical(v, progreso);
  const nombres = [...html.matchAll(/<h3>(.*?)<\/h3>/g)].map(m=>m[1]);
  assert.deepEqual(nombres, Array.from(progreso.etapas, e=>e.titulo).reverse());
  assert.equal(JSON.stringify(progreso),original);
  const inicio = V.inicioFamiliar(v,'En curso','',true,null);
  assert.ok(inicio.indexOf('Propuesta del Comité') < inicio.indexOf('Respuesta familiar'));
});

test('El cierre por adopción mantiene las cuatro etapas y la actuación conjunta sin duplicarla',()=>{
  const p=V.obtenerProgreso({...base,estado:'CERRADA',resultadoCierre:'ADOPCION_FORMALIZADA',
    autorizacionPreadoptiva:{registradaEl:fecha,inicioRegistradoEl:fecha,fechaInicioConvivencia:'2026-11-20'},
    seguimientoFamiliar:{cierreRegistradoEl:'2026-12-22T10:00:00-05:00'}});
  assert.equal(p.estado,'Adopción formalizada');
  assert.equal(p.etapas[1].texto,'Aceptada');
  assert.ok(p.etapas.every(e=>e.clase==='completado'));
  assert.equal(p.eventos.filter(e=>/convivencia/i.test(e.titulo)).length,1);
  assert.match(p.eventos.find(e=>/Autorización/.test(e.titulo)).detalle,/20.11.2026/);
  assert.equal(p.eventos.at(-1).titulo,'Adopción formalizada');
});
test('El Comité ve el impedimento del cierre y no puede iniciarlo',()=>{
  const html=V.panelCierre({estadoCierre:'CURSO',impedimentoAdopcion:'Solicitud pendiente',puedeCerrar:false},'COMITE');
  assert.match(html,/Solicitud pendiente/);
  assert.doesNotMatch(html,/data-cierre/);
});

test('Las líneas horizontal y vertical muestran la misma fecha de interrupción sin perder el inicio',()=>{
  const caso={...base,estado:'CERRADA',respuestaFamiliar:'ACEPTADA',resultadoCierre:'INTERRUPCION_CONVIVENCIA',
    autorizacionPreadoptiva:{registradaEl:fecha, inicioRegistradoEl:fecha,fechaInicioConvivencia:'2026-11-20'},
    interrupcionRegistrada:true,seguimientoFamiliar:{interrupcionRegistradaEl:'2026-11-23T01:30:00Z'}};
  const progreso=V.obtenerProgreso(caso);
  assert.equal(progreso.etapas[3].fecha,fecha);
  assert.equal(progreso.estado,'Cierre por interrupción');
  assert.ok(V.estado(caso,true).includes(progreso.estado));
  for(const html of [V.inicioFamiliar(caso,progreso.estado,progreso.mensaje,false,null),V.progresoVertical(caso)])
    assert.ok(html.includes('22/11/2026'));
});
test('La revocación conserva la fecha de aceptación y muestra el cierre en el paso de acompañamiento',()=>{
  const caso={...base,estado:'CERRADA',resultadoCierre:'REVOCACION_ASIGNACION',
    seguimientoFamiliar:{cierreRegistradoEl:'2026-11-25T12:00:00-05:00'}};
  for(const html of [V.inicioFamiliar(caso,'','',false,null),V.progresoVertical(caso)]){
    assert.ok(html.includes('25/11/2026'));
    assert.ok(html.includes('20/11/2026'));
  }
});
test('El historial utiliza títulos legibles para las incidencias y las interrupciones',()=>{
  const pro=vm.runInNewContext(fs.readFileSync('src/main/resources/static/profesionales.js','utf8')+';Profesionales');
  assert.equal(pro.etiqueta('INTERRUPCION_REGISTRADA'),'Interrupción registrada');
  assert.equal(pro.etiqueta('INCIDENCIA_ASIGNACION_REVISADA'),'Incidencia de asignación revisada');
});
