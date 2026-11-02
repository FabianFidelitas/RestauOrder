package com.restauorder.controller;

import com.restauorder.domain.Pedido;
import com.restauorder.service.PagoService;
import com.restauorder.service.PedidoService;
import java.math.BigDecimal;
import java.util.List;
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
@RequestMapping("/pago")
public class PagoController {

    private final PagoService pagoService;
    private final PedidoService pedidoService;
    private final MessageSource messageSource;

    // Mostrar todos los pagos.
    @GetMapping("/listado")
    public String listado(Model model) {

        var pagos = pagoService.getPagos();

        model.addAttribute("pagos", pagos);
        model.addAttribute("totalPagos", pagos.size());

        model.addAttribute(
                "pedidos",
                pedidoService.getPedidosPorEstado("ENTREGADO")
        );

        return "pago/listado";
    }

    // Mostrar el formulario de pago de un pedido.
    @GetMapping("/nuevo/{idPedido}")
    public String nuevo(
            @PathVariable("idPedido") Integer idPedido,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            Pedido pedido = pedidoService.getPedido(idPedido)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El pedido seleccionado no existe."
                    ));

            if (!"ENTREGADO".equals(pedido.getEstado())) {
                throw new IllegalStateException(
                        "Solo se pueden registrar pagos "
                        + "de pedidos entregados."
                );
            }

            var pagos = pagoService.getPagosPorPedido(idPedido);

            BigDecimal totalPagado = BigDecimal.ZERO;

            for (var pago : pagos) {
                totalPagado = totalPagado.add(pago.getMonto());
            }

            BigDecimal saldoPendiente =
                    pedido.getTotal().subtract(totalPagado);

            if (saldoPendiente.signum() <= 0) {
                throw new IllegalStateException(
                        "El pedido no tiene saldo pendiente."
                );
            }

            model.addAttribute("pedido", pedido);
            model.addAttribute("pagos", pagos);
            model.addAttribute("totalPagado", totalPagado);
            model.addAttribute("saldoPendiente", saldoPendiente);

            model.addAttribute(
                    "metodosPago",
                    List.of(
                            "EFECTIVO",
                            "TARJETA",
                            "SINPE",
                            "TRANSFERENCIA"
                    )
            );

            return "pago/nuevo";

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/pago/listado";
        }
    }

    // Registrar un pago total o parcial.
    @PostMapping("/guardar")
    public String guardar(
            @RequestParam("idPedido") Integer idPedido,
            @RequestParam("metodoPago") String metodoPago,
            @RequestParam("monto") BigDecimal monto,
            @RequestParam(value = "propina", defaultValue = "0")
            BigDecimal propina,
            @RequestParam(value = "referencia", required = false)
            String referencia,
            RedirectAttributes redirectAttributes) {

        try {
            pagoService.registrarPago(
                    idPedido,
                    metodoPago,
                    monto,
                    propina,
                    referencia
            );

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "pago.registrado",
                            "El pago se registró correctamente."
                    )
            );

            return "redirect:/pago/pedido/" + idPedido;

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al registrar el pago", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "pago.error.integridad",
                            "No se pudo registrar el pago. "
                            + "Revise los datos ingresados."
                    )
            );

        } catch (Exception e) {
            log.error("Error inesperado al registrar el pago", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "pago.error.guardar",
                            "Ocurrió un error al registrar el pago."
                    )
            );
        }

        return "redirect:/pago/listado";
    }

    // Consultar los pagos y el saldo de un pedido.
    @GetMapping("/pedido/{idPedido}")
    public String porPedido(
            @PathVariable("idPedido") Integer idPedido,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            Pedido pedido = pedidoService.getPedido(idPedido)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El pedido seleccionado no existe."
                    ));

            var pagos = pagoService.getPagosPorPedido(idPedido);

            BigDecimal totalPagado = BigDecimal.ZERO;
            BigDecimal totalPropinas = BigDecimal.ZERO;

            for (var pago : pagos) {
                totalPagado = totalPagado.add(pago.getMonto());
                totalPropinas = totalPropinas.add(pago.getPropina());
            }

            model.addAttribute("pedido", pedido);
            model.addAttribute("pagos", pagos);
            model.addAttribute("totalPagos", pagos.size());
            model.addAttribute("totalPagado", totalPagado);
            model.addAttribute("totalPropinas", totalPropinas);

            model.addAttribute(
                    "saldoPendiente",
                    pedido.getTotal().subtract(totalPagado)
            );

            return "pago/pedido";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/pago/listado";
        }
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