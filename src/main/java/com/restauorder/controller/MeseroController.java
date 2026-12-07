package com.restauorder.controller;

import com.restauorder.service.MesaService;
import com.restauorder.service.PedidoService;
import com.restauorder.service.SucursalService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/** Escritorio de trabajo del personal de servicio en salón. */
@Controller
@RequestMapping("/mesero")
public class MeseroController {

    private final MesaService mesaService;
    private final PedidoService pedidoService;
    private final SucursalService sucursalService;

    public MeseroController(MesaService mesaService, PedidoService pedidoService,
            SucursalService sucursalService) {
        this.mesaService = mesaService;
        this.pedidoService = pedidoService;
        this.sucursalService = sucursalService;
    }

    @GetMapping({"", "/", "/tablero"})
    public String tablero(Model model) {
        var mesas = mesaService.getMesas();
        var pedidos = pedidoService.getPedidos();
        model.addAttribute("mesas", mesas);
        model.addAttribute("pedidos", pedidos.stream().limit(8).toList());
        model.addAttribute("sucursales", sucursalService.getSucursales(true));
        model.addAttribute("mesasDisponibles", mesas.stream().filter(m -> "DISPONIBLE".equals(m.getEstado())).count());
        model.addAttribute("mesasOcupadas", mesas.stream().filter(m -> "OCUPADA".equals(m.getEstado())).count());
        model.addAttribute("pedidosActivos", pedidos.stream().filter(p ->
                "PENDIENTE".equals(p.getEstado()) || "EN_PREPARACION".equals(p.getEstado()) || "LISTO".equals(p.getEstado())).count());
        return "mesero/tablero";
    }
    @GetMapping("/mesas")
    public String mesas(Model model) {
        model.addAttribute("mesas", mesaService.getMesas());
        return "mesero/mesas";
    }

}
