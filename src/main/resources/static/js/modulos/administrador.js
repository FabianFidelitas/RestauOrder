(() => {
    const boton = document.getElementById('adAbrirMenu');
    const lateral = document.getElementById('adSidebar');

    if (boton && lateral) {
        boton.addEventListener('click', () => lateral.classList.toggle('ad-open'));
        document.addEventListener('click', (event) => {
            if (window.innerWidth <= 700 && lateral.classList.contains('ad-open')
                    && !lateral.contains(event.target) && !boton.contains(event.target)) {
                lateral.classList.remove('ad-open');
            }
        });
    }

    // Mantiene una sola categoría desplegada para que el menú no crezca demasiado.
    const grupos = document.querySelectorAll('.ad-nav-group');
    grupos.forEach((grupo) => {
        grupo.addEventListener('toggle', () => {
            if (!grupo.open) return;
            grupos.forEach((otro) => {
                if (otro !== grupo) otro.open = false;
            });
        });
    });
})();
