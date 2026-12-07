package com.restauorder.controller;

import com.restauorder.service.EmpresaService;
import lombok.RequiredArgsConstructor;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class IndexController {

    private final EmpresaService empresaService;
    @GetMapping({"/", "/login"})
    public String inicio(Model model) {
        model.addAttribute("empresasActivas", empresaService.getEmpresasActivas());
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
        return "redirect:/menu/menu";
    }
}
