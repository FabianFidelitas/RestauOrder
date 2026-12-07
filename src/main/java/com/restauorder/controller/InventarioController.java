package com.restauorder.controller;

import com.restauorder.domain.Empleado;
import com.restauorder.domain.Inventario;
import com.restauorder.service.EmpleadoService;
import com.restauorder.service.InventarioService;
import com.restauorder.service.SucursalService;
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
@RequestMapping("/inventario")
public class InventarioController {

    private final InventarioService inventarioService;
    private final EmpleadoService empleadoService;
    private final SucursalService sucursalService;
    private final MessageSource messageSource;

    // Mostrar el inventario y permitir filtros.
    @GetMapping("/listado")
    public String listado(
            @RequestParam(value = "sucursalId", required = false)
            Integer sucursalId,
            @RequestParam(value = "bajoMinimo", defaultValue = "false")
            boolean bajoMinimo,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            var inventarios = sucursalId == null
                    ? (bajoMinimo
                            ? inventarioService.getInventarioBajoMinimo()
                            : inventarioService.getInventarios())
                    : (bajoMinimo
                            ? inventarioService
                                    .getInventarioBajoMinimoPorSucursal(sucursalId)
                            : inventarioService
                                    .getInventarioPorSucursal(sucursalId));

            model.addAttribute("seccionAdmin", "inventario");
            model.addAttribute("inventarios", inventarios);
            model.addAttribute("totalInventarios", inventarios.size());
            model.addAttribute("sucursalId", sucursalId);
            model.addAttribute("bajoMinimo", bajoMinimo);

            model.addAttribute(
                    "sucursales",
                    sucursalService.getSucursales(false)
            );

            return "inventario/listado";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/inventario/listado";
        }
    }

    // Mostrar el formulario para ajustar existencias.
    @GetMapping("/ajustar/{id}")
    public String mostrarAjuste(
            @PathVariable("id") Integer id,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            Inventario inventario = inventarioService.getInventario(id)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El inventario seleccionado no existe."
                    ));

            model.addAttribute("seccionAdmin", "inventario");
            model.addAttribute("inventario", inventario);

            model.addAttribute(
                    "empleados",
                    empleadoService.getEmpleadosActivosPorSucursal(
                            inventario.getSucursal().getId()
                    )
            );

            return "inventario/ajuste";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/inventario/listado";
        }
    }

    // Registrar una entrada o salida manual.
    @PostMapping("/ajustar")
    public String ajustar(
            @RequestParam("idInventario") Integer idInventario,
            @RequestParam("cantidad") Integer cantidad,
            @RequestParam("tipo") String tipo,
            @RequestParam("idEmpleado") Integer idEmpleado,
            @RequestParam(value = "observacion", required = false)
            String observacion,
            RedirectAttributes redirectAttributes) {

        try {
            Empleado empleado = empleadoService.getEmpleado(idEmpleado)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El empleado seleccionado no existe."
                    ));

            inventarioService.ajustarExistencias(
                    idInventario,
                    cantidad,
                    tipo,
                    empleado,
                    observacion
            );

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "inventario.ajustado",
                            "Las existencias se actualizaron correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al ajustar el inventario", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "inventario.error.integridad",
                            "No se pudo registrar el ajuste. "
                            + "Revise los datos seleccionados."
                    )
            );

        } catch (Exception e) {
            log.error("Error inesperado al ajustar el inventario", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "inventario.error.ajustar",
                            "Ocurrió un error al ajustar el inventario."
                    )
            );
        }

        return "redirect:/inventario/listado";
    }

    // Actualizar el stock mínimo.
    @PostMapping("/stockMinimo")
    public String actualizarStockMinimo(
            @RequestParam("idInventario") Integer idInventario,
            @RequestParam("stockMinimo") Integer stockMinimo,
            RedirectAttributes redirectAttributes) {

        try {
            inventarioService.actualizarStockMinimo(
                    idInventario,
                    stockMinimo
            );

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "inventario.minimo.actualizado",
                            "El stock mínimo se actualizó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (Exception e) {
            log.error("Error inesperado al actualizar el stock mínimo", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "inventario.error.minimo",
                            "Ocurrió un error al actualizar el stock mínimo."
                    )
            );
        }

        return "redirect:/inventario/listado";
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