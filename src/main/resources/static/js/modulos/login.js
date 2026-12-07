(function () {
    "use strict";
    const formulario = document.getElementById("loginForm");
    if (!formulario) return;

    const contrasena = document.getElementById("contrasena");
    const botonContrasena = document.getElementById("alternarContrasena");
    const avisoMayusculas = document.getElementById("avisoMayusculas");

    botonContrasena.addEventListener("click", function () {
        const mostrar = contrasena.type === "password";
        contrasena.type = mostrar ? "text" : "password";
        botonContrasena.setAttribute("aria-pressed", String(mostrar));
        botonContrasena.setAttribute("aria-label", mostrar ? window.roText["ui.ocultar.contrasena"] : window.roText["ui.mostrar.contrasena"]);
        botonContrasena.querySelector("use").setAttribute("href", mostrar ? "#icono-eye-off" : "#icono-eye");
    });

    function revisarMayusculas(evento) {
        avisoMayusculas.hidden = !evento.getModifierState("CapsLock");
    }
    contrasena.addEventListener("keydown", revisarMayusculas);
    contrasena.addEventListener("keyup", revisarMayusculas);
    contrasena.addEventListener("blur", function () { avisoMayusculas.hidden = true; });

})();
