document.addEventListener('DOMContentLoaded', () => {
  const contenedor = document.getElementById('compraDetalles');
  const boton = document.getElementById('agregarDetalleCompra');
  if (!contenedor || !boton) return;

  let indice = 1;
  boton.addEventListener('click', () => {
    const original = contenedor.querySelector('.compra-detalle');
    if (!original) return;

    const fila = original.cloneNode(true);
    fila.dataset.index = String(indice);
    fila.querySelectorAll('[name]').forEach((campo) => {
      campo.name = campo.name.replace(/\[0\]/g, `[${indice}]`);
      if (campo.tagName === 'SELECT') campo.selectedIndex = 0;
      else campo.value = campo.type === 'number' && campo.name.endsWith('.cantidad') ? '1' : '';
    });

    const quitar = document.createElement('div');
    quitar.className = 'ad-field';
    quitar.innerHTML = '<button class="ad-action-link ad-danger-link" type="button">' + window.roText["ui.quitar.producto"] + '</button>';
    quitar.querySelector('button').addEventListener('click', () => fila.remove());
    fila.appendChild(quitar);

    contenedor.appendChild(fila);
    indice += 1;
  });
});
