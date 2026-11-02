package com.restauorder.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class IndexController {

    // Mostrar únicamente la vista inicial.
    @GetMapping({"/", "/login"})
    public String inicio() {
        return "index";
    }
}
