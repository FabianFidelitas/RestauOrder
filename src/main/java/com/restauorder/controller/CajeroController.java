package com.restauorder.controller;

import com.restauorder.service.FacturaService;
import com.restauorder.service.PagoService;
import com.restauorder.service.PedidoService;
import java.math.BigDecimal;
import java.util.Comparator;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/** Escritorio de trabajo del personal de caja. */
@Controller
@RequestMapping("/cajero")
public class CajeroController {

    private final PedidoService pedidoService;
    private final PagoService pagoService;
    private final FacturaService facturaService;

    public CajeroController(PedidoService pedidoService, PagoService pagoService,
            FacturaService facturaService) {
        this.pedidoService = pedidoService;
        this.pagoService = pagoService;
        this.facturaService = facturaService;
    }

    @GetMapping({"", "/", "/tablero"})
    public String tablero(Model model) {
        var pedidosPorCobrar = pedidoService.getPedidosPorEstado("ENTREGADO");
        var pagos = pagoService.getPagos();
        var facturas = facturaService.getFacturas();
        BigDecimal totalCobrado = pagos.stream()
                .map(p -> p.getMonto() == null ? BigDecimal.ZERO : p.getMonto())
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        model.addAttribute("pedidosPorCobrar", pedidosPorCobrar);
        model.addAttribute("totalPorCobrar", pedidosPorCobrar.size());
        model.addAttribute("totalPagos", pagos.size());
        model.addAttribute("totalFacturas", facturas.size());
        model.addAttribute("totalCobrado", totalCobrado);
        model.addAttribute("pagosRecientes", pagos.stream()
                .sorted(Comparator.comparing(
                        com.restauorder.domain.Pago::getFechaHora,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(5).toList());
        return "cajero/tablero";
    }
}
