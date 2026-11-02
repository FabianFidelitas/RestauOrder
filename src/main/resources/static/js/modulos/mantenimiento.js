/* Interacciones de interfaz del módulo de Mantenimiento. Las escrituras se hacen en el backend. */
document.addEventListener('DOMContentLoaded', () => {
    const sidebar = document.getElementById('mtSidebar');
    const menu = document.getElementById('mtAbrirMenu');
    if (sidebar && menu) {
        menu.addEventListener('click', () => {
            const open = sidebar.classList.toggle('mt-sidebar-abierta');
            menu.setAttribute('aria-expanded', String(open));
        });
    }
    const abrir = (id) => {
        const panel = document.getElementById(id);
        if (!panel) return;
        panel.hidden = false;
        panel.scrollIntoView({ behavior: 'smooth', block: 'start' });
        panel.querySelector('input:not([type="hidden"])')?.focus({preventScroll: true});
    };
    document.querySelectorAll('[data-abrir-form]').forEach(btn => btn.addEventListener('click', () => abrir(btn.dataset.abrirForm)));
    document.querySelectorAll('[data-cerrar-form]').forEach(btn => btn.addEventListener('click', () => {
        const panel = document.getElementById(btn.dataset.cerrarForm);
        if (panel) panel.hidden = true;
    }));
    if (new URLSearchParams(window.location.search).get('nuevo') === '1') {
        ['nuevaActualizacion','nuevaTarea','nuevaIncidencia'].forEach(id => {
            if (document.getElementById(id)) abrir(id);
        });
    }
    const input = document.querySelector('[data-buscar-registros]');
    if (input) {
        const registros = [...document.querySelectorAll('[data-registro]')];
        const vacio = document.querySelector('[data-sin-resultados]');
        const filtrar = () => {
            const texto = input.value.trim().toLocaleLowerCase('es');
            let encontrados = 0;
            registros.forEach(el => {
                const mostrar = el.textContent.toLocaleLowerCase('es').includes(texto);
                el.hidden = !mostrar;
                if (mostrar) encontrados++;
            });
            if (vacio) vacio.hidden = encontrados > 0 || registros.length === 0;
        };
        input.addEventListener('input', filtrar);
    }
});
