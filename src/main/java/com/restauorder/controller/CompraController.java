package com.restauorder.controller;

import com.restauorder.domain.Compra;
import com.restauorder.service.CompraService;
import com.restauorder.service.EmpleadoService;
import com.restauorder.service.ProductoService;
import com.restauorder.service.ProveedorService;
import com.restauorder.service.SucursalService;
import jakarta.validation.Valid;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Slf4j
@Controller
@RequiredArgsConstructor
@RequestMapping("/compra")
public class CompraController {

    private final CompraService compraService;
    private final SucursalService sucursalService;
    private final ProveedorService proveedorService;
    private final EmpleadoService empleadoService;
    private final ProductoService productoService;
    private final MessageSource messageSource;

    // Permitir solamente los datos necesarios para registrar.
    // Los totales, la fecha y el estado se asignan en el servicio.
    @InitBinder("compra")
    public void configurarFormulario(WebDataBinder binder) {
        binder.setAllowedFields(
                "sucursal.id",
                "proveedor.id",
                "empleado.id",
                "detalles[*].producto.id",
                "detalles[*].cantidad",
                "detalles[*].costoUnitario"
        );
    }

    // Mostrar el listado de compras.
    @GetMapping("/listado")
    public String listado(Model model) {

        var compras = compraService.getCompras();

        model.addAttribute("compras", compras);
        model.addAttribute("totalCompras", compras.size());

        return "compra/listado";
    }

    // Mostrar el formulario para registrar una compra.
    @GetMapping("/nuevo")
    public String nuevo(Model model) {

        model.addAttribute("compra", new Compra());
        cargarDatosFormulario(model);

        return "compra/nueva";
    }

    // Registrar una compra con sus productos.
    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("compra") Compra compra,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "compra.error.validacion",
                            "Revise los datos ingresados de la compra."
                    )
            );

            return "redirect:/compra/nuevo";
        }

        try {
            compraService.registrarCompra(compra);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "compra.registrada",
                            "La compra se registró correctamente."
                    )
            );

            return "redirect:/compra/listado";

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al registrar la compra", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "compra.error.integridad",
                            "No se pudo registrar la compra. "
                            + "Revise los datos seleccionados."
                    )
            );

        } catch (Exception e) {
            log.error("Error inesperado al registrar la compra", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "compra.error.guardar",
                            "Ocurrió un error al registrar la compra."
                    )
            );
        }

        return "redirect:/compra/nuevo";
    }

    // Recibir una compra y aumentar el inventario.
    @PostMapping("/recibir")
    public String recibir(
            @RequestParam("idCompra") Integer idCompra,
            RedirectAttributes redirectAttributes) {

        try {
            compraService.recibirCompra(idCompra);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "compra.recibida",
                            "La compra se recibió correctamente "
                            + "y el inventario fue actualizado."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al recibir la compra", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    "No se pudo recibir la compra "
                    + "por un conflicto con los datos del inventario."
            );

        } catch (Exception e) {
            log.error("Error inesperado al recibir la compra", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "compra.error.recibir",
                            "Ocurrió un error al recibir la compra."
                    )
            );
        }

        return "redirect:/compra/listado";
    }

    // Anular una compra que no haya sido recibida.
    @PostMapping("/anular")
    public String anular(
            @RequestParam("idCompra") Integer idCompra,
            RedirectAttributes redirectAttributes) {

        try {
            compraService.anularCompra(idCompra);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "compra.anulada",
                            "La compra se anuló correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (Exception e) {
            log.error("Error inesperado al anular la compra", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "compra.error.anular",
                            "Ocurrió un error al anular la compra."
                    )
            );
        }

        return "redirect:/compra/listado";
    }

    // Eliminar una compra registrada que no haya sido recibida.
    @PostMapping("/eliminar")
    public String eliminar(
            @RequestParam("idCompra") Integer idCompra,
            RedirectAttributes redirectAttributes) {

        try {
            compraService.delete(idCompra);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mensaje.eliminado",
                            "La compra se eliminó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al eliminar la compra", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    "No se puede eliminar la compra "
                    + "porque tiene registros asociados."
            );

        } catch (Exception e) {
            log.error("Error inesperado al eliminar la compra", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "compra.error.eliminar",
                            "Ocurrió un error al eliminar la compra."
                    )
            );
        }

        return "redirect:/compra/listado";
    }

    // Cargar las opciones del formulario.
    private void cargarDatosFormulario(Model model) {

        model.addAttribute(
                "sucursales",
                sucursalService.getSucursales(true)
        );

        model.addAttribute(
                "proveedores",
                proveedorService.getProveedores(true)
        );

        model.addAttribute(
                "empleados",
                empleadoService.getEmpleados(true)
        );

        model.addAttribute(
                "productos",
                productoService.getProductos(true)
        );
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