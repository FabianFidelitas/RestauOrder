package com.restauorder.controller;

import com.restauorder.domain.MovimientoInventario;
import com.restauorder.service.MovimientoInventarioService;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/movimientoInventario")
public class MovimientoInventarioController {

    private final MovimientoInventarioService movimientoInventarioService;

    // Mostrar todos los movimientos.
    @GetMapping("/listado")
    public String listado(Model model) {

        model.addAttribute("seccionAdmin", "inventario");
        cargarListado(
                model,
                movimientoInventarioService.getMovimientos()
        );

        return "movimientoInventario/listado";
    }

    // Mostrar un movimiento.
    @GetMapping("/ver/{id}")
    public String ver(
            @PathVariable("id") Integer id,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            validarId(id);

            MovimientoInventario movimiento =
                    movimientoInventarioService.getMovimiento(id);

            model.addAttribute("seccionAdmin", "inventario");
            model.addAttribute("movimiento", movimiento);

            return "movimientoInventario/ver";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/movimientoInventario/listado";
        }
    }

    // Mostrar movimientos de una sucursal.
    @GetMapping("/sucursal/{idSucursal}")
    public String porSucursal(
            @PathVariable("idSucursal") Integer idSucursal,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            validarId(idSucursal);

            model.addAttribute("seccionAdmin", "inventario");
            cargarListado(
                    model,
                    movimientoInventarioService
                            .getMovimientosPorSucursal(idSucursal)
            );

            model.addAttribute(
                    "filtro",
                    "Movimientos de la sucursal #" + idSucursal
            );

            return "movimientoInventario/listado";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/movimientoInventario/listado";
        }
    }

    // Mostrar movimientos de un producto.
    @GetMapping("/producto/{idProducto}")
    public String porProducto(
            @PathVariable("idProducto") Integer idProducto,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            validarId(idProducto);

            model.addAttribute("seccionAdmin", "inventario");
            cargarListado(
                    model,
                    movimientoInventarioService
                            .getMovimientosPorProducto(idProducto)
            );

            model.addAttribute(
                    "filtro",
                    "Movimientos del producto #" + idProducto
            );

            return "movimientoInventario/listado";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/movimientoInventario/listado";
        }
    }

    // Mostrar movimientos de un tipo.
    @GetMapping("/tipo")
    public String porTipo(
            @RequestParam("tipo") String tipo,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            validarTipo(tipo);

            model.addAttribute("seccionAdmin", "inventario");
            cargarListado(
                    model,
                    movimientoInventarioService.getMovimientosPorTipo(tipo)
            );

            model.addAttribute("tipoSeleccionado", tipo);
            model.addAttribute("filtro", "Tipo de movimiento: " + tipo);

            return "movimientoInventario/listado";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/movimientoInventario/listado";
        }
    }

    // Mostrar movimientos entre dos fechas y horas.
    @GetMapping("/fechas")
    public String porFechas(
            @RequestParam(value = "fechaInicio", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fechaInicio,
            @RequestParam(value = "fechaFin", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime fechaFin,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            model.addAttribute("seccionAdmin", "inventario");
            cargarListado(
                    model,
                    movimientoInventarioService.getMovimientosPorFecha(
                            fechaInicio,
                            fechaFin
                    )
            );

            model.addAttribute("fechaInicio", fechaInicio);
            model.addAttribute("fechaFin", fechaFin);
            model.addAttribute(
                    "filtro",
                    "Movimientos entre las fechas seleccionadas"
            );

            return "movimientoInventario/listado";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/movimientoInventario/listado";
        }
    }

    // Cargar los datos compartidos por los listados.
    private void cargarListado(
            Model model,
            List<MovimientoInventario> movimientos) {

        model.addAttribute("movimientos", movimientos);
        model.addAttribute("totalMovimientos", movimientos.size());

        model.addAttribute(
                "tipos",
                List.of(
                        "ENTRADA_COMPRA",
                        "SALIDA_PEDIDO",
                        "AJUSTE_ENTRADA",
                        "AJUSTE_SALIDA",
                        "DEVOLUCION"
                )
        );
    }

    // Validar los tipos permitidos.
    private void validarTipo(String tipo) {

        if (!"ENTRADA_COMPRA".equals(tipo)
                && !"SALIDA_PEDIDO".equals(tipo)
                && !"AJUSTE_ENTRADA".equals(tipo)
                && !"AJUSTE_SALIDA".equals(tipo)
                && !"DEVOLUCION".equals(tipo)) {
            throw new IllegalArgumentException(
                    "El tipo de movimiento no es válido."
            );
        }
    }

    // Validar identificadores.
    private void validarId(Integer id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Debe indicar un ID válido."
            );
        }
    }
}