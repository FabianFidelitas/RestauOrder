/* Inicio y Menú & recetas: dos vistas internas del módulo de Cocina. */
(function () {
    "use strict";

    const selector = document.getElementById("sucursalInterna");
    if (selector) {
        selector.addEventListener("change", function () {
            const url = new URL(window.location.href);
            url.searchParams.set("sucursalId", selector.value);
            window.location.assign(url.toString());
        });
    }

    const ayuda = document.getElementById("ayudaCocina");
    if (ayuda) {
        ayuda.addEventListener("click", function () {
            window.alert("Inicio: resumen de la sucursal. Cocina: tablero de pedidos y sus estados. Menú: productos y existencias de la sucursal. Las tres secciones pertenecen al módulo Cocina.");
        });
    }

    const grid = document.getElementById("gridRecetas");
    if (!grid) return;

    const tarjetas = Array.from(grid.querySelectorAll(".ck-receta-card"));
    const buscar = document.getElementById("buscarReceta");
    const filtros = Array.from(document.querySelectorAll("[data-stock-filtro]"));
    const categorias = Array.from(document.querySelectorAll("[data-cat-card]"));
    const sinResultados = document.getElementById("sinRecetas");
    let estadoStock = "todos";
    let categoriaElegida = "todas";

    function normalizar(texto) {
        return String(texto || "").toLocaleLowerCase("es")
            .normalize("NFD").replace(/[\u0300-\u036f]/g, "");
    }

    function actualizar() {
        const texto = normalizar(buscar ? buscar.value.trim() : "");
        let visibles = 0;
        tarjetas.forEach(function (tarjeta) {
            const coincidencia = normalizar(
                (tarjeta.dataset.nombre || "") + " " + (tarjeta.dataset.descripcion || "")
            ).includes(texto);
            const coincideCategoria = categoriaElegida === "todas"
                || tarjeta.dataset.categoria === categoriaElegida;
            const stock = Number(tarjeta.dataset.stock || 0);
            const coincideStock = estadoStock === "todos"
                || (estadoStock === "disponible" && stock > 0)
                || (estadoStock === "agotado" && stock <= 0);
            tarjeta.hidden = !(coincidencia && coincideCategoria && coincideStock);
            if (!tarjeta.hidden) visibles++;
        });
        if (sinResultados) sinResultados.hidden = visibles !== 0 || tarjetas.length === 0;
        filtros.forEach(function (boton) {
            const activo = boton.dataset.stockFiltro === estadoStock;
            boton.classList.toggle("activo", activo);
            boton.setAttribute("aria-pressed", String(activo));
        });
        categorias.forEach(function (boton) {
            const activo = boton.dataset.categoria === categoriaElegida;
            boton.classList.toggle("seleccionada", activo);
            boton.setAttribute("aria-pressed", String(activo));
        });
    }

    if (buscar) buscar.addEventListener("input", actualizar);
    filtros.forEach(function (boton) {
        boton.addEventListener("click", function () {
            estadoStock = boton.dataset.stockFiltro;
            actualizar();
        });
    });
    categorias.forEach(function (boton) {
        boton.setAttribute("aria-pressed", "false");
        boton.addEventListener("click", function () {
            categoriaElegida = categoriaElegida === boton.dataset.categoria
                ? "todas" : boton.dataset.categoria;
            actualizar();
            grid.scrollIntoView({ behavior: "smooth", block: "start" });
        });
    });
    actualizar();
})();
