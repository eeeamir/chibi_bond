const {test} = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const dir = 'src/main/resources/static/';
const read = name => fs.readFileSync(dir + name, 'utf8');

test('Las nueve páginas comparten la identidad visual y los controles', () => {
  const pages = fs.readdirSync(dir).filter(f => f.endsWith('.html'));
  assert.equal(pages.length, 9);
  for (const page of pages) {
    const html = read(page);
    assert.match(html, /href="chibibond.css"/);
    assert.match(html, /src="chibibond.js"/);
    for (const [, source] of html.matchAll(/<script[^>]*>([\s\S]*?)<\/script>/g)) {
      new vm.Script(source, {filename: page});
    }
  }
});

test('La captura bloquea envíos repetidos sin interferir con un formulario disponible', () => {
  let capture, blocked = 0;
  const document = {
    createElement: () => ({}), head: {append() {}},
    addEventListener(name, fn, useCapture) {
      assert.equal(name, 'submit');
      assert.ok(useCapture);
      capture = fn;
    }
  };
  vm.runInNewContext(read('chibibond.js'), {document});
  const button = {disabled: false};
  const event = {target: {querySelector: () => button, getAttribute: () => null},
    preventDefault() {}, stopImmediatePropagation() {blocked++;}};
  capture(event);
  assert.equal(blocked, 0);
  button.disabled = true;
  capture(event);
  capture({...event, submitter: button});
  assert.equal(blocked, 2);
});

for (const id of ['formLogin', 'formCodigo']) {
  test(id + ' bloquea el doble envío, admite reintento y protege la redirección', async () => {
    const elements = {};
    const get = key => elements[key] ??= {
      value: '123456', focus() {}, button: {disabled:false},
      querySelector() {return this.button;},
      addEventListener(name, fn) {this[name] = fn;}
    };
    let calls = 0, resolve;
    const ctx = vm.createContext({
      document: {getElementById: get, querySelectorAll: () => []},
      CamposFormulario: {revisar: () => true, error() {}},
      TextEncoder, sessionStorage: {setItem() {}}, location: {},
      Sesion: {inicio: () => 'funcionario.html'}, setTimeout() {},
      fetch() {calls++; return new Promise(r => {resolve = r;});}
    });
    vm.runInContext(read('index.html').split('<script>').pop().split('</script>')[0], ctx);
    vm.runInContext('pendiente={identificador:"123456"}', ctx);
    const form = get(id);
    const send = () => form.submit({preventDefault() {},currentTarget:form});
    const first = send();
    await send();
    assert.equal(calls, 1);
    assert.equal(form.button.disabled, true);
    resolve({ok:false, status:400, json:async()=>({})});
    await first;
    assert.equal(form.button.disabled, false);
    const retry = send();
    resolve({ok:true, json:async()=>({})});
    await retry;
    assert.equal(form.button.disabled, true);
    assert.equal(calls, 2);
  });
}
