package com.restauorder.controller;

import com.restauorder.domain.Proveedor;
import com.restauorder.service.EmpresaService;
import com.restauorder.service.ProveedorService;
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
@RequestMapping("/proveedor")
public class ProveedorController {

    private final ProveedorService proveedorService;
    private final EmpresaService empresaContext;
    private final MessageSource messageSource;

    // Permitir solamente los campos del formulario.
    @InitBinder("proveedor")
    public void configurarFormulario(WebDataBinder binder) {
        binder.setAllowedFields(
                "id",
                "empresa.id",
                "nombre",
                "identificacion",
                "telefono",
                "correo",
                "direccion",
                "activo"
        );
    }

    // Mostrar los proveedores y el formulario de registro.
    @GetMapping("/listado")
    public String listado(Model model) {

        cargarDatos(model);

        model.addAttribute("proveedor", new Proveedor());

        return "proveedor/listado";
    }

    // Mostrar el formulario para modificar un proveedor.
    @GetMapping("/modificar/{id}")
    public String modificar(
            @PathVariable("id") Integer id,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            Proveedor proveedor = proveedorService.getProveedor(id)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El proveedor seleccionado no existe."
                    ));

            model.addAttribute("proveedor", proveedor);
            cargarDatos(model);

            return "proveedor/modifica";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/proveedor/listado";
        }
    }

    // Registrar o modificar un proveedor.
    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("proveedor") Proveedor proveedor,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "proveedor.error.validacion",
                            "Revise los datos ingresados del proveedor."
                    )
            );

            return "redirect:/proveedor/listado";
        }

        try {
            proveedorService.save(proveedor);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mensaje.actualizado",
                            "El proveedor se guardó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al guardar el proveedor", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "proveedor.error.integridad",
                            "No se pudo guardar el proveedor. "
                            + "Revise los datos y la empresa seleccionada."
                    )
            );

        } catch (Exception e) {
            log.error("Error inesperado al guardar el proveedor", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "proveedor.error.guardar",
                            "Ocurrió un error al guardar el proveedor."
                    )
            );
        }

        return "redirect:/proveedor/listado";
    }

    // Eliminar un proveedor.
    @PostMapping("/eliminar")
    public String eliminar(
            @RequestParam("idProveedor") Integer idProveedor,
            RedirectAttributes redirectAttributes) {

        try {
            proveedorService.delete(idProveedor);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mensaje.eliminado",
                            "El proveedor se eliminó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al eliminar el proveedor", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    "No se puede eliminar el proveedor "
                    + "porque tiene registros asociados."
            );

        } catch (Exception e) {
            log.error("Error inesperado al eliminar el proveedor", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "proveedor.error.eliminar",
                            "Ocurrió un error al eliminar el proveedor."
                    )
            );
        }

        return "redirect:/proveedor/listado";
    }

    // Cargar los datos utilizados por las vistas.
    private void cargarDatos(Model model) {
        model.addAttribute("seccionAdmin", "proveedores");

        var proveedores = proveedorService.getProveedores(false);

        model.addAttribute("proveedores", proveedores);
        model.addAttribute("totalProveedores", proveedores.size());

        model.addAttribute(
                "empresas",
                java.util.List.of(empresaContext.getEmpresaActualOptional().orElseThrow())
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