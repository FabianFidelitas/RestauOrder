document.addEventListener('DOMContentLoaded', () => {
  const contenedor = document.getElementById('pedidoDetalles');
  const boton = document.getElementById('agregarProductoPedido');
  if (!contenedor || !boton) return;
  let indice = 1;
  boton.addEventListener('click', () => {
    const original = contenedor.querySelector('.pedido-detalle');
    if (!original) return;
    const fila = original.cloneNode(true);
    fila.dataset.index = String(indice);
    fila.querySelectorAll('[name]').forEach(campo => {
      campo.name = campo.name.replace(/\[0\]/g, `[${indice}]`);
      if (campo.tagName === 'SELECT') campo.selectedIndex = 0;
      else if (campo.name.endsWith('.cantidad')) campo.value = '1';
      else campo.value = '';
    });
    const contenedorBoton = document.createElement('div');
    contenedorBoton.className = 'ad-field ad-field-wide';
    contenedorBoton.innerHTML = '<button type="button" class="ad-action-link quitar-producto">' + window.roText["ui.quitar.este.producto"] + '</button>';
    contenedorBoton.querySelector('button').addEventListener('click', () => fila.remove());
    fila.appendChild(contenedorBoton);
    contenedor.appendChild(fila);
    indice += 1;
  });
});
