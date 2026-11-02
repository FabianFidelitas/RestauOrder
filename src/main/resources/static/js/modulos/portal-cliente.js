// RestauOrder - Carrito visual, categorías y filtros.
// IMPORTANTE: NO ENVÍA PEDIDOS NI ACTUALIZA INVENTARIOS EN MYSQL.
document.addEventListener("DOMContentLoaded", function () {
    "use strict";

    const tarjetas = [...document.querySelectorAll(".pc-producto")];
    const carrito = new Map();
    const favoritos = new Set();
    const claveFavoritos = "restauorder-favoritos-v1";
    const lista = document.getElementById("lineasPedido");
    const vacio = document.getElementById("carritoVacio");
    const buscar = document.getElementById("buscarProducto");
    const btnLimpiar = document.getElementById("limpiarBusqueda");
    const btnContinuar = document.getElementById("continuarPedido");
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

    // Los favoritos son una preferencia de la interfaz, NO se escriben en MySQL.
    try {
        const guardados = JSON.parse(localStorage.getItem(claveFavoritos) || "[]");
        if (Array.isArray(guardados)) guardados.forEach(id => favoritos.add(String(id)));
    } catch (_) { /* El catálogo funciona aunque no haya almacenamiento local. */ }
    function guardarFavoritos() {
        try { localStorage.setItem(claveFavoritos, JSON.stringify([...favoritos])); }
        catch (_) { /* Ignorar entornos sin localStorage. */ }
    }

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
        let cantidad = 0;
        for (const [id, p] of carrito) {
            cantidad += p.cantidad;
            subtotal += p.precio * p.cantidad;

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
        document.getElementById("totalPedido").textContent = moneda(subtotal);
        vacio.hidden = cantidad > 0;
        btnContinuar.disabled = cantidad === 0;
    }

    tarjetas.forEach(tarjeta => {
        const boton = tarjeta.querySelector("[data-agregar]");
        if (!boton) return;
        const id = String(tarjeta.dataset.id);
        const stock = Math.max(0, Number(tarjeta.dataset.stock) || 0);
        const precio = precioSeguro(tarjeta.dataset.precio);
        const nombre = tarjeta.dataset.nombre || "Producto";
        const categoria = tarjeta.dataset.categoriaNombre || "Producto";
        boton.addEventListener("click", () => {
            if (stock < 1) return;
            if (carrito.has(id)) cambiarCantidad(id, 1);
            else {
                carrito.set(id, { id, precio, stock, nombre, categoria, cantidad: 1 });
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
        const consulta = buscar.value.trim().toLocaleLowerCase("es");
        tarjetas.forEach(tarjeta => {
            const id = String(tarjeta.dataset.id);
            const texto = ((tarjeta.dataset.nombre || "") + " " + (tarjeta.dataset.descripcion || "") + " " + (tarjeta.dataset.categoriaNombre || "")).toLocaleLowerCase("es");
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
        document.querySelectorAll("[data-categoria]").forEach(b => {
            const activo = !soloFavoritos && categoriaActual === b.dataset.categoria;
            b.setAttribute("aria-pressed", String(activo));
        });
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
    document.getElementById("navMenu").addEventListener("click", () => { verTodo(); cerrarLateral(); });
    document.getElementById("navFavoritos").addEventListener("click", verFavoritos);
    document.getElementById("enfocarBusqueda").addEventListener("click", () => { buscar.focus(); document.getElementById("listaProductos").scrollIntoView({ block: "nearest", behavior: "smooth" }); });
    document.querySelectorAll("[data-categoria]").forEach(b => b.addEventListener("click", () => {
        categoriaActual = b.dataset.categoria;
        soloFavoritos = false;
        filtrar();
    }));

    // Menú lateral responsive y acceso al panel de pedido.
    const lateral = document.getElementById("menuLateral");
    const fondo = document.getElementById("fondoMenu");
    const abrir = document.getElementById("abrirMenu");
    function cerrarLateral() {
        lateral.classList.remove("abierto");
        fondo.hidden = true;
        abrir.setAttribute("aria-expanded", "false");
    }
    abrir.addEventListener("click", () => {
        lateral.classList.add("abierto");
        fondo.hidden = false;
        abrir.setAttribute("aria-expanded", "true");
    });
    document.getElementById("cerrarMenu").addEventListener("click", cerrarLateral);
    fondo.addEventListener("click", cerrarLateral);
    document.addEventListener("keydown", e => { if (e.key === "Escape") cerrarLateral(); });
    document.querySelectorAll("[data-ver-pedido]").forEach(b => b.addEventListener("click", () => {
        cerrarLateral();
        const panel = document.getElementById("panelPedido");
        panel.scrollIntoView({ behavior: "smooth", block: "start" });
        panel.focus({ preventScroll: true });
    }));

    // El botón continuar solo presenta un resumen; NO llama a ningún endpoint de escritura.
    btnContinuar.addEventListener("click", () => {
        if (!carrito.size) return;
        const contenedor = document.getElementById("resumenLineas");
        contenedor.replaceChildren();
        let subtotal = 0;
        for (const p of carrito.values()) {
            subtotal += p.precio * p.cantidad;
            const fila = textoElemento("div", "pc-resumen-linea", "");
            fila.append(textoElemento("span", "", p.cantidad + "× " + p.nombre));
            fila.append(textoElemento("strong", "", moneda(p.precio * p.cantidad)));
            contenedor.append(fila);
        }
        document.getElementById("resumenTotal").textContent = moneda(subtotal);
        const notas = document.getElementById("indicacionesPedido").value.trim();
        const notasEl = document.getElementById("resumenNotas");
        notasEl.textContent = notas ? "Indicaciones: " + notas : "";
        notasEl.hidden = !notas;
        if (window.bootstrap) bootstrap.Modal.getOrCreateInstance(document.getElementById("modalResumen")).show();
    });
    mostrarPedido();
    filtrar();
});
