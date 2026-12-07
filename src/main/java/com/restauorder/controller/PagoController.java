package com.restauorder.controller;

import com.restauorder.domain.Pedido;
import com.restauorder.service.PagoService;
import com.restauorder.service.PedidoService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Comparator;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.security.core.Authentication;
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
    public String listado(Model model, Authentication cuenta) {

        var pagos = pagoService.getPagos().stream()
                .sorted(Comparator.comparing(
                        com.restauorder.domain.Pago::getFechaHora,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        model.addAttribute("pagos", pagos);
        model.addAttribute("totalPagos", pagos.size());

        model.addAttribute(
                "pedidos",
                pedidoService.getPedidosPorEstado("ENTREGADO")
        );

        if (esPanelAdministrativo(cuenta)) {
            prepararVistaAdministrador(model, cuenta, "pagos");
            BigDecimal totalCobrado = pagos.stream()
                    .map(p -> p.getMonto() == null ? BigDecimal.ZERO : p.getMonto())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal totalPropinas = pagos.stream()
                    .map(p -> p.getPropina() == null ? BigDecimal.ZERO : p.getPropina())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            model.addAttribute("totalCobrado", totalCobrado);
            model.addAttribute("totalPropinas", totalPropinas);
            return "administrador/pagos";
        }

        return "pago/listado";
    }

    // Mostrar el formulario de pago de un pedido.
    @GetMapping("/nuevo/{idPedido}")
    public String nuevo(
            @PathVariable("idPedido") Integer idPedido,
            Model model,
            RedirectAttributes redirectAttributes,
            Authentication cuenta) {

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

            if (esPanelAdministrativo(cuenta)) {
                prepararVistaAdministrador(model, cuenta, "pagos");
                return "administrador/pago-nuevo";
            }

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
            RedirectAttributes redirectAttributes,
            Authentication cuenta) {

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

            if (esPanelAdministrativo(cuenta)) {
                prepararVistaAdministrador(model, cuenta, "pagos");
                return "administrador/pago-pedido";
            }

            return "pago/pedido";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/pago/listado";
        }
    }

    private boolean esPanelAdministrativo(Authentication cuenta) {
        return cuenta != null && cuenta.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority())
                        || "ROLE_GERENTE".equals(authority.getAuthority()));
    }

    private void prepararVistaAdministrador(Model model, Authentication cuenta, String seccion) {
        model.addAttribute("seccionAdmin", seccion);
        model.addAttribute("correoAdministrador", cuenta == null ? "Administrador" : cuenta.getName());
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