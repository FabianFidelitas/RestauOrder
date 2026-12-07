package com.restauorder.controller;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class IndexController {

    // Mostrar únicamente la vista inicial.
    @GetMapping({"/", "/login"})
    public String inicio() {
        return "index";
    }

    @GetMapping("/inicio")
    public String area(Authentication cuenta) {
        var permisos = cuenta.getAuthorities();
        if (permisos.stream().anyMatch(p -> p.getAuthority().equals("ROLE_ADMIN"))) {
            return "redirect:/administrador/seleccionar-empresa";
        }
        if (permisos.stream().anyMatch(p -> p.getAuthority().equals("ROLE_GERENTE"))) {
            return "redirect:/gerente/seleccionar-sucursal";
        }
        if (permisos.stream().anyMatch(p -> p.getAuthority().equals("ROLE_COCINA"))) {
            return "redirect:/cocina/tablero";
        }
        if (permisos.stream().anyMatch(p -> p.getAuthority().equals("ROLE_MANTENIMIENTO"))) {
            return "redirect:/mantenimiento/personal";
        }
        if (permisos.stream().anyMatch(p -> p.getAuthority().equals("ROLE_CAJERO"))) {
            return "redirect:/cajero/tablero";
        }
        if (permisos.stream().anyMatch(p -> p.getAuthority().equals("ROLE_MESERO"))) {
            return "redirect:/mesero/tablero";
        }
        // Las cuentas CLIENTE continúan entrando al menú público autenticado.
        return "redirect:/menu/menu";
    }
}
