package com.restauorder.controller;

import com.restauorder.domain.Factura;
import com.restauorder.service.FacturaService;
import com.restauorder.service.PedidoService;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Slf4j
@Controller
@RequiredArgsConstructor
@RequestMapping("/factura")
public class FacturaController {

    private final FacturaService facturaService;
    private final PedidoService pedidoService;
    private final MessageSource messageSource;

    // Mostrar las facturas y los pedidos pagados.
    @GetMapping("/listado")
    public String listado(Model model) {

        var facturas = facturaService.getFacturas();

        model.addAttribute("facturas", facturas);
        model.addAttribute("totalFacturas", facturas.size());

        model.addAttribute(
                "pedidos",
                pedidoService.getPedidosPorEstado("PAGADO")
        );

        return "factura/listado";
    }

    // Mostrar una factura.
    @GetMapping("/ver/{id}")
    public String ver(
            @PathVariable("id") Integer id,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            Factura factura = facturaService.getFactura(id);

            model.addAttribute("factura", factura);

            return "factura/ver";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/factura/listado";
        }
    }

    // Generar una factura a partir de un pedido pagado.
    @PostMapping("/generar")
    public String generar(
            @RequestParam("idPedido") Integer idPedido,
            RedirectAttributes redirectAttributes) {

        try {
            Factura factura = facturaService.generarFactura(idPedido);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "factura.generada",
                            "La factura se generó correctamente."
                    )
            );

            return "redirect:/factura/ver/" + factura.getId();

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al generar la factura", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "factura.error.integridad",
                            "No se pudo generar la factura. "
                            + "Verifique que el pedido no esté facturado "
                            + "y que sus datos sean válidos."
                    )
            );

        } catch (Exception e) {
            log.error("Error inesperado al generar la factura", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "factura.error.generar",
                            "Ocurrió un error al generar la factura."
                    )
            );
        }

        return "redirect:/factura/listado";
    }

    // Anular una factura emitida.
    @PostMapping("/anular")
    public String anular(
            @RequestParam("idFactura") Integer idFactura,
            RedirectAttributes redirectAttributes) {

        try {
            facturaService.anularFactura(idFactura);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "factura.anulada",
                            "La factura se anuló correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (Exception e) {
            log.error("Error inesperado al anular la factura", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "factura.error.anular",
                            "Ocurrió un error al anular la factura."
                    )
            );
        }

        return "redirect:/factura/listado";
    }

    // Consultar messages.properties con un texto de respaldo.
    private String mensaje(String codigo, String textoPredeterminado) {

        return messageSource.getMessage(
                codigo,
                null,
                textoPredeterminado,
                Locale.getDefault()
        );
    }
}