// RestauOrder - Carrito, filtros y envío de pedidos reales al servidor.
// El servidor vuelve a validar precios, sucursal, productos y existencias antes de guardar.
document.addEventListener("DOMContentLoaded", function () {
    "use strict";

    const {cliente, empresa, confirmada} = document.body.dataset;
    const claveCarrito = sucursal => `restauorder-carrito-${cliente}-${empresa}-${sucursal}`;
    if (confirmada) {
        try { sessionStorage.removeItem(claveCarrito(confirmada)); } catch (_) {}
    }
    const claveSucursal = `restauorder-sucursal-${cliente}-${empresa}`;
    if (!document.getElementById("listaProductos")) {
        try {
            const ultima = sessionStorage.getItem(claveSucursal);
            if (ultima) document.querySelectorAll("#navMenu, #navFavoritos, [data-ver-pedido]").forEach(enlace => {
                const url = new URL(enlace.href);
                url.searchParams.set("sucursalId", ultima);
                enlace.href = url;
            });
        } catch (_) {}
        const boton = document.getElementById("autoPedidos");
        if (boton) {
            boton.hidden = false;
            let activa = true;
            try { activa = sessionStorage.getItem("historial-auto") !== "pausa"; } catch (_) {}
            function mostrarEstado() {
                boton.setAttribute("aria-pressed", String(activa));
                boton.textContent = activa ? "↻ Actualización automática" : "↻ Actualización pausada";
            }
            boton.addEventListener("click", () => {
                activa = !activa;
                try { sessionStorage.setItem("historial-auto", activa ? "activa" : "pausa"); } catch (_) {}
                mostrarEstado();
            });
            mostrarEstado();
            window.setInterval(() => {
                if (activa && !document.hidden && !document.querySelector("details[open], .modal.show")) location.reload();
            }, 60000);
        }
        return;
    }
    window.addEventListener("pageshow", event => { if (event.persisted) location.reload(); });

    const tarjetas = [...document.querySelectorAll(".pc-producto")];
    const carrito = new Map();
    const favoritos = new Set();
    const claveFavoritos = `restauorder-favoritos-${cliente || "vista"}-${empresa}`;
    const lista = document.getElementById("lineasPedido");
    const vacio = document.getElementById("carritoVacio");
    const buscar = document.getElementById("buscarProducto");
    const btnLimpiar = document.getElementById("limpiarBusqueda");
    const btnContinuar = document.getElementById("continuarPedido");
    const formConfirmar = document.getElementById("formConfirmarPedido");
    const hiddenDetalles = document.getElementById("detallesPedidoForm");
    const btnConfirmar = document.getElementById("confirmarPedido");
    const titulo = document.getElementById("tituloCatalogo");
    const subtitulo = document.getElementById("subtituloCatalogo");
    const sinResultados = document.getElementById("sinResultados");
    const btnTodo = document.getElementById("filtroTodo");
    const btnFav = document.getElementById("filtroFavoritos");
    let categoriaActual = "todo";
    let soloFavoritos = false;

    const moneda = monto => "₡" + monto.toLocaleString("es-CR", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
    const precioSeguro = valor => {
        const n = Number(valor);
        return Number.isFinite(n) && n >= 0 ? n : 0;
    };
    const porcentajeSeguro = valor => {
        const n = Number(valor);
        return Number.isFinite(n) && n >= 0 && n <= 100 ? n : 0;
    };
    const normalizar = texto => String(texto || "").toLocaleLowerCase("es")
        .normalize("NFD").replace(/[\u0300-\u036f]/g, "");
    const impuestoLinea = (precio, cantidad, porcentaje) =>
        Math.round((precio * cantidad * porcentaje / 100 + Number.EPSILON) * 100) / 100;

    // Los favoritos son una preferencia de la interfaz, NO se escriben en MySQL.
    try {
        const guardados = JSON.parse(localStorage.getItem(claveFavoritos) || "[]");
        if (Array.isArray(guardados)) guardados.forEach(id => favoritos.add(String(id)));
    } catch (_) { /* El catálogo funciona aunque no haya almacenamiento local. */ }
    function guardarFavoritos() {
        try { localStorage.setItem(claveFavoritos, JSON.stringify([...favoritos])); }
        catch (_) { /* Ignorar entornos sin localStorage. */ }
    }

    const sucursal = formConfirmar.elements.sucursalId.value;
    const indicaciones = document.getElementById("indicacionesPedido");
    try { if (sucursal) sessionStorage.setItem(claveSucursal, sucursal); } catch (_) {}
    let borrador = {};
    try { borrador = JSON.parse(sessionStorage.getItem(claveCarrito(sucursal))) || {}; } catch (_) {}
    indicaciones.value = typeof borrador.notas === "string" ? borrador.notas : "";
    function guardarCarrito() {
        if (!cliente || !sucursal) return;
        const cantidades = Object.fromEntries([...carrito].map(([id, p]) => [id, p.cantidad]));
        try { sessionStorage.setItem(claveCarrito(sucursal), JSON.stringify({cantidades, notas: indicaciones.value})); } catch (_) {}
    }
    indicaciones.addEventListener("input", guardarCarrito);

    function cambiarCantidad(id, cambio) {
        const producto = carrito.get(id);
        if (!producto) return;
        producto.cantidad = Math.max(0, Math.min(producto.stock, producto.cantidad + cambio));
        if (producto.cantidad === 0) carrito.delete(id);
        mostrarPedido();
    }

    function textoElemento(tag, clase, contenido) {
        const el = document.createElement(tag);
        if (clase) el.className = clase;
        el.textContent = contenido;
        return el;
    }

    function mostrarPedido() {
        lista.replaceChildren();
        let subtotal = 0;
        let impuestos = 0;
        let cantidad = 0;
        for (const [id, p] of carrito) {
            cantidad += p.cantidad;
            subtotal += p.precio * p.cantidad;
            impuestos += impuestoLinea(p.precio, p.cantidad, p.impuestoPct);

            const fila = textoElemento("div", "pc-linea", "");
            const ladoCantidad = textoElemento("div", "pc-linea-cantidad", "");
            ladoCantidad.append(textoElemento("span", "pc-numero", p.cantidad + "×"));
            const botones = textoElemento("div", "pc-linea-acciones", "");
            for (const [s, n, etiqueta] of [["−", -1, "Quitar una unidad"], ["+", 1, "Agregar una unidad"]]) {
                const b = textoElemento("button", "", s);
                b.type = "button";
                b.setAttribute("aria-label", etiqueta + " de " + p.nombre);
                if (n > 0 && p.cantidad >= p.stock) b.disabled = true;
                b.addEventListener("click", () => cambiarCantidad(id, n));
                botones.append(b);
            }
            ladoCantidad.append(botones);
            const nombre = textoElemento("div", "pc-linea-nombre", "");
            nombre.append(textoElemento("strong", "", p.nombre));
            nombre.append(textoElemento("small", "", p.categoria));
            fila.append(ladoCantidad, nombre, textoElemento("strong", "", moneda(p.precio * p.cantidad)));
            lista.append(fila);
        }
        document.querySelectorAll("[data-cantidad-total]").forEach(el => {
            el.textContent = cantidad;
            if (el.classList.contains("pc-contador")) el.hidden = cantidad === 0;
        });
        document.getElementById("subtotalPedido").textContent = moneda(subtotal);
        document.getElementById("impuestoPedido").textContent = moneda(impuestos);
        document.getElementById("totalPedido").textContent = moneda(subtotal + impuestos);
        vacio.hidden = cantidad > 0;
        btnContinuar.disabled = cantidad === 0;
        guardarCarrito();
    }

    tarjetas.forEach(tarjeta => {
        const boton = tarjeta.querySelector("[data-agregar]");
        if (!boton) return;
        const id = String(tarjeta.dataset.id);
        const stock = Math.max(0, Number(tarjeta.dataset.stock) || 0);
        const precio = precioSeguro(tarjeta.dataset.precio);
        const impuestoPct = porcentajeSeguro(tarjeta.dataset.impuesto);
        const nombre = tarjeta.dataset.nombre || "Producto";
        const categoria = tarjeta.dataset.categoriaNombre || "Producto";
        const guardada = borrador.cantidades?.[id];
        if (!boton.disabled && Number.isInteger(guardada) && guardada > 0 && stock > 0) {
            carrito.set(id, {id, precio, impuestoPct, stock, nombre, categoria, cantidad: Math.min(stock, guardada)});
        }
        boton.addEventListener("click", () => {
            if (stock < 1) return;
            if (carrito.has(id)) cambiarCantidad(id, 1);
            else {
                carrito.set(id, { id, precio, impuestoPct, stock, nombre, categoria, cantidad: 1 });
                mostrarPedido();
            }
        });
        // El ícono favorito se dibuja sobre la imagen, igual que en la referencia.
        const favorito = textoElemento("button", "pc-favorito", "♡");
        favorito.type = "button";
        favorito.title = "Guardar en favoritos";
        favorito.setAttribute("aria-label", "Marcar " + nombre + " como favorito");
        const dibujarFavorito = () => {
            const activo = favoritos.has(id);
            favorito.textContent = activo ? "♥" : "♡";
            favorito.setAttribute("aria-pressed", String(activo));
        };
        favorito.addEventListener("click", () => {
            if (favoritos.has(id)) favoritos.delete(id); else favoritos.add(id);
            guardarFavoritos();
            dibujarFavorito();
            filtrar();
        });
        tarjeta.querySelector(".pc-producto-foto").append(favorito);
        dibujarFavorito();
    });

    // Los filtros se ejecutan solo sobre productos recibidos desde Thymeleaf.
    function filtrar() {
        let visibles = 0;
        const consulta = normalizar(buscar.value.trim());
        tarjetas.forEach(tarjeta => {
            const id = String(tarjeta.dataset.id);
            const texto = normalizar((tarjeta.dataset.nombre || "") + " " + (tarjeta.dataset.descripcion || "") + " " + (tarjeta.dataset.categoriaNombre || ""));
            const coincide = (categoriaActual === "todo" || tarjeta.dataset.categoria === categoriaActual)
                && (!soloFavoritos || favoritos.has(id)) && texto.includes(consulta);
            tarjeta.hidden = !coincide;
            if (coincide) visibles++;
        });
        sinResultados.hidden = visibles > 0 || tarjetas.length === 0;
        btnLimpiar.hidden = buscar.value === "";
        btnFav.setAttribute("aria-pressed", String(soloFavoritos));
        btnTodo.setAttribute("aria-pressed", String(!soloFavoritos && categoriaActual === "todo"));
        btnTodo.classList.toggle("pc-filtro-activo", !soloFavoritos && categoriaActual === "todo");
        btnFav.classList.toggle("pc-filtro-activo", soloFavoritos);
        document.querySelectorAll("button[data-categoria]").forEach(b => {
            const activo = !soloFavoritos && categoriaActual === b.dataset.categoria;
            b.setAttribute("aria-pressed", String(activo));
        });
        document.getElementById("navFavoritos").classList.toggle("activo", soloFavoritos);
        document.getElementById("navMenu").classList.toggle("activo", !soloFavoritos);
        titulo.textContent = soloFavoritos ? "Mis favoritos" : categoriaActual === "todo" ? "Productos del menú" : "Productos de la categoría";
        subtitulo.textContent = soloFavoritos ? "Tus productos guardados en este navegador" : "Explora los productos de la sucursal seleccionada";
    }
    function verTodo() { categoriaActual = "todo"; soloFavoritos = false; buscar.value = ""; filtrar(); }
    function verFavoritos() { categoriaActual = "todo"; soloFavoritos = true; filtrar(); cerrarLateral(); }
    buscar.addEventListener("input", filtrar);
    btnLimpiar.addEventListener("click", () => { buscar.value = ""; filtrar(); buscar.focus(); });
    btnTodo.addEventListener("click", verTodo);
    btnFav.addEventListener("click", verFavoritos);
    document.getElementById("verTodo").addEventListener("click", verTodo);
    document.getElementById("restablecerFiltros").addEventListener("click", verTodo);
    document.getElementById("navMenu").addEventListener("click", event => { event.preventDefault(); verTodo(); cerrarLateral(); });
    document.getElementById("navFavoritos").addEventListener("click", event => { event.preventDefault(); verFavoritos(); });
    document.querySelectorAll("button[data-categoria]").forEach(b => b.addEventListener("click", () => {
        categoriaActual = b.dataset.categoria;
        soloFavoritos = false;
        filtrar();
    }));

    // Menú lateral responsive y acceso al panel de pedido.
    function cerrarLateral() {
        document.getElementById("adSidebar").classList.remove("ad-open");
    }
    function verPedido() {
        cerrarLateral();
        const panel = document.getElementById("panelPedido");
        panel.scrollIntoView({behavior: "smooth", block: "start"});
        panel.focus({preventScroll: true});
    }
    document.querySelectorAll("[data-ver-pedido]").forEach(b => b.addEventListener("click", event => {
        event.preventDefault();
        verPedido();
    }));

    // Continuar presenta el resumen y prepara la confirmación del pedido real.
    btnContinuar.addEventListener("click", () => {
        if (!carrito.size) return;
        const contenedor = document.getElementById("resumenLineas");
        contenedor.replaceChildren();
        let subtotal = 0;
        let impuestos = 0;
        for (const p of carrito.values()) {
            subtotal += p.precio * p.cantidad;
            impuestos += impuestoLinea(p.precio, p.cantidad, p.impuestoPct);
            const fila = textoElemento("div", "pc-resumen-linea", "");
            fila.append(textoElemento("span", "", p.cantidad + "× " + p.nombre));
            fila.append(textoElemento("strong", "", moneda(p.precio * p.cantidad)));
            contenedor.append(fila);
        }
        document.getElementById("resumenImpuestos").textContent = moneda(impuestos);
        document.getElementById("resumenTotal").textContent = moneda(subtotal + impuestos);
        const notas = document.getElementById("indicacionesPedido").value.trim();
        const notasEl = document.getElementById("resumenNotas");
        notasEl.textContent = notas ? "Indicaciones: " + notas : "";
        notasEl.hidden = !notas;
        if (window.bootstrap) bootstrap.Modal.getOrCreateInstance(document.getElementById("modalResumen")).show();
    });

    if (formConfirmar) {
        formConfirmar.addEventListener("submit", function (event) {
            if (!carrito.size) {
                event.preventDefault();
                return;
            }
            hiddenDetalles.replaceChildren();
            const agregarOculto = (nombre, valor) => {
                const campo = document.createElement("input");
                campo.type = "hidden";
                campo.name = nombre;
                campo.value = String(valor ?? "");
                hiddenDetalles.append(campo);
            };
            const indicaciones = document.getElementById("indicacionesPedido").value.trim();
            document.getElementById("formIndicaciones").value = indicaciones;
            let indice = 0;
            for (const producto of carrito.values()) {
                agregarOculto(`detalles[${indice}].productoId`, producto.id);
                agregarOculto(`detalles[${indice}].cantidad`, producto.cantidad);
                agregarOculto(`detalles[${indice}].notas`, "");
                indice++;
            }
            if (btnConfirmar) {
                btnConfirmar.disabled = true;
                btnConfirmar.textContent = "Enviando pedido…";
            }
        });
    }
    mostrarPedido();
    filtrar();
    const vista = new URLSearchParams(location.search).get("vista");
    if (vista === "favoritos") verFavoritos();
    if (vista === "carrito") verPedido();
});
