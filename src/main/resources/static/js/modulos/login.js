// Interacciones visuales. No autentica ni concede permisos.
(function () {
    "use strict";
    const formulario = document.getElementById("loginForm");
    if (!formulario) return;

    const botonIngresar = document.getElementById("botonIngresar");
    const textoIngresar = document.getElementById("textoIngresar");
    const contrasena = document.getElementById("contrasena");
    const botonContrasena = document.getElementById("alternarContrasena");
    const avisoMayusculas = document.getElementById("avisoMayusculas");

    // La selección cambia la apariencia y el texto del botón.
    function actualizarRol() {
        const seleccionado = formulario.querySelector('input[name="rolVista"]:checked');
        textoIngresar.textContent = "Ingresar como " + seleccionado.dataset.nombre;
    }
    formulario.querySelectorAll('input[name="rolVista"]').forEach(function (radio) {
        radio.addEventListener("change", actualizarRol);
    });
    actualizarRol();

    // Mostrar u ocultar la contraseña sin modificar su valor.
    botonContrasena.addEventListener("click", function () {
        const mostrar = contrasena.type === "password";
        contrasena.type = mostrar ? "text" : "password";
        botonContrasena.setAttribute("aria-pressed", String(mostrar));
        botonContrasena.setAttribute("aria-label", mostrar ? "Ocultar contraseña" : "Mostrar contraseña");
        botonContrasena.querySelector("use").setAttribute("href", mostrar ? "#icono-eye-off" : "#icono-eye");
    });

    function revisarMayusculas(evento) {
        avisoMayusculas.hidden = !evento.getModifierState("CapsLock");
    }
    contrasena.addEventListener("keydown", revisarMayusculas);
    contrasena.addEventListener("keyup", revisarMayusculas);
    contrasena.addEventListener("blur", function () { avisoMayusculas.hidden = true; });

    // Interceptar el envío: esta entrega contiene únicamente la vista.
    // No guardar contraseñas en localStorage, sessionStorage ni cookies.
    formulario.addEventListener("submit", function (evento) {
        evento.preventDefault();
        if (!formulario.reportValidity()) return;
        if (window.bootstrap) {
            bootstrap.Modal.getOrCreateInstance(document.getElementById("avisoAcceso")).show();
        } else {
            window.alert("El inicio de sesión todavía no está disponible.");
        }
    });
    botonIngresar.disabled = false;
})();
