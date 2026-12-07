/* Cocina: filtros, reloj y refresco del tablero. Los cambios de estado son POST reales. */
(function () {
    "use strict";
    const tablero = document.getElementById("tableroCocina");
    if (!tablero) return;

    const tarjetas = Array.from(tablero.querySelectorAll(".ck-pedido"));
    const botonesFiltro = Array.from(document.querySelectorAll("[data-filtro]"));
    const contadorPorTipo = { SALON: "cantidadSalon", LLEVAR: "cantidadLlevar", DOMICILIO: "cantidadDomicilio" };
    let filtro = "TODOS";
    let segundosParaActualizar = 30;

    try {
        filtro = sessionStorage.getItem("ckFiltro") || "TODOS";
    } catch (e) { /* El tablero también funciona si el navegador bloquea el almacenamiento. */ }

    Object.keys(contadorPorTipo).forEach(function (tipo) {
        const el = document.getElementById(contadorPorTipo[tipo]);
        if (el) el.textContent = String(tarjetas.filter(t => t.dataset.tipo === tipo).length);
    });

    function filtrar(tipo) {
        filtro = tipo;
        tarjetas.forEach(function (t) { t.hidden = tipo !== "TODOS" && t.dataset.tipo !== tipo; });
        botonesFiltro.forEach(function (b) {
            const activo = b.dataset.filtro === tipo;
            b.classList.toggle("activo", activo);
            b.setAttribute("aria-pressed", String(activo));
        });
        tablero.querySelectorAll(".ck-columna").forEach(function (col) {
            const visibles = Array.from(col.querySelectorAll(".ck-pedido")).filter(t => !t.hidden);
            const estado = col.querySelector("[data-contador-col]");
            if (estado) estado.textContent = String(visibles.length);
            const vacio = col.querySelector(".ck-vacio");
            if (vacio) vacio.hidden = visibles.length > 0;
        });
        try { sessionStorage.setItem("ckFiltro", tipo); } catch (e) {}
    }
    botonesFiltro.forEach(function (b) { b.addEventListener("click", function () { filtrar(b.dataset.filtro); }); });
    if (!botonesFiltro.some(b => b.dataset.filtro === filtro)) filtro = "TODOS";
    filtrar(filtro);

    const estadoActualizacion = document.getElementById("estadoActualizacion");
    if (estadoActualizacion) estadoActualizacion.textContent = "Actualización automática cada 30 s";

    const botonRecargar = document.getElementById("recargarCocina");
    if (botonRecargar) {
        botonRecargar.addEventListener("click", function () { window.location.reload(); });
    }

    const selectorSucursal = document.getElementById("sucursalCocina");
    if (selectorSucursal) {
        selectorSucursal.addEventListener("change", function () {
            window.location.assign("/cocina?sucursalId=" + encodeURIComponent(selectorSucursal.value));
        });
    }

    // El botón POST se deshabilita al enviar para evitar clics repetidos.
    document.querySelectorAll(".ck-form-estado").forEach(function (form) {
        form.addEventListener("submit", function () {
            const button = form.querySelector("button[type='submit']");
            if (button) { button.disabled = true; button.textContent = "Guardando…"; }
        });
    });

    // Actualiza el tiempo transcurrido de cada comanda sin añadir fecha/hora al encabezado.
    function actualizarTiemposPedidos() {
        const ahora = new Date();
        tarjetas.forEach(function (t) {
            const ms = Number(t.dataset.creado);
            if (!ms) return;
            const min = Math.max(0, Math.floor((ahora.getTime() - ms) / 60000));
            const tiempo = t.querySelector(".ck-tiempo-texto");
            if (tiempo) tiempo.textContent = min + " min";
            const atrasado = t.dataset.estado === "PENDIENTE" ? min >= 10 : t.dataset.estado === "EN_PREPARACION" && min >= 20;
            const ficha = t.querySelector(".ck-tiempo");
            if (ficha) ficha.classList.toggle("demorado", atrasado);
        });
    }
    actualizarTiemposPedidos();
    window.setInterval(actualizarTiemposPedidos, 15000);
    window.setInterval(function () {
        if (document.hidden) return;
        segundosParaActualizar--;
        if (segundosParaActualizar <= 0) window.location.reload();
    }, 1000);
})();
