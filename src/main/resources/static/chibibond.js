(() => {
  // También cubre Enter y requestSubmit() en formularios creados en diálogos.
  document.addEventListener('submit', event => {
    const boton = event.submitter || event.target.querySelector('button[type=submit],input[type=submit]');
    if (boton?.disabled || event.target.getAttribute('aria-busy') === 'true') {
      event.preventDefault();
      event.stopImmediatePropagation();
    }
  }, true);
})();
