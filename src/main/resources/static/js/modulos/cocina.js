/* Cocina: filtros, reloj y refresco del tablero. Los cambios de estado son POST reales. */
(function () {
    "use strict";
    const tablero = document.getElementById("tableroCocina");
    if (!tablero) return;

    const tarjetas = Array.from(tablero.querySelectorAll(".ck-pedido"));
    const botonesFiltro = Array.from(document.querySelectorAll("[data-filtro]"));
    const contadorPorTipo = { SALON: "cantidadSalon", LLEVAR: "cantidadLlevar", DOMICILIO: "cantidadDomicilio" };
    let filtro = "TODOS";
    let compacta = false;
    let actualizacion = true;
    let segundosParaActualizar = 30;

    try {
        filtro = sessionStorage.getItem("ckFiltro") || "TODOS";
        compacta = sessionStorage.getItem("ckCompacta") === "true";
        actualizacion = sessionStorage.getItem("ckAutorefresh") !== "false";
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

    const botonCompacta = document.getElementById("vistaCompacta");
    function alternarVista() {
        document.body.classList.toggle("ck-compacta", compacta);
        botonCompacta.setAttribute("aria-pressed", String(compacta));
        botonCompacta.querySelector("span").textContent = compacta ? "Vista cómoda" : "Vista compacta";
    }
    alternarVista();
    botonCompacta.addEventListener("click", function () {
        compacta = !compacta;
        alternarVista();
        try { sessionStorage.setItem("ckCompacta", String(compacta)); } catch (e) {}
    });

    const botonAutomatico = document.getElementById("actualizacionAutomatica");
    const estadoActualizacion = document.getElementById("estadoActualizacion");
    function refrescarTexto() {
        botonAutomatico.setAttribute("aria-pressed", String(actualizacion));
        botonAutomatico.textContent = actualizacion ? "Pausar actualización" : "Reanudar actualización";
        estadoActualizacion.textContent = actualizacion ? "Actualización cada 30 s" : "Actualización pausada";
    }
    refrescarTexto();
    botonAutomatico.addEventListener("click", function () {
        actualizacion = !actualizacion;
        segundosParaActualizar = 30;
        refrescarTexto();
        try { sessionStorage.setItem("ckAutorefresh", String(actualizacion)); } catch (e) {}
    });
    document.getElementById("recargarCocina").addEventListener("click", function () { window.location.reload(); });
    document.getElementById("ayudaCocina").addEventListener("click", function () {
        window.alert("Nuevos → En preparación → Listos → Entregados. Los cambios se guardan en la base de datos. La pantalla se actualiza cada 30 segundos, salvo que pauses la actualización.");
    });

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

    // Fecha y reloj de Costa Rica (no calculados a partir del navegador del restaurante).
    function actualizarReloj() {
        const ahora = new Date();
        const fecha = new Intl.DateTimeFormat("es-CR", { timeZone: "America/Costa_Rica", weekday: "long", day: "numeric", month: "short" }).format(ahora);
        const hora = new Intl.DateTimeFormat("es-CR", { timeZone: "America/Costa_Rica", hour: "2-digit", minute: "2-digit", hour12: false }).format(ahora);
        const fechaEl = document.getElementById("fechaCocina");
        const horaEl = document.getElementById("horaCocina");
        if (fechaEl) fechaEl.textContent = fecha.charAt(0).toUpperCase() + fecha.slice(1);
        if (horaEl) horaEl.textContent = hora;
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
    actualizarReloj();
    window.setInterval(actualizarReloj, 15000);
    window.setInterval(function () {
        if (!actualizacion || document.hidden) return;
        segundosParaActualizar--;
        if (segundosParaActualizar <= 0) window.location.reload();
    }, 1000);
})();
