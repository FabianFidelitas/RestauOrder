package com.restauorder.controller;

import com.restauorder.domain.Empleado;
import com.restauorder.service.EmpleadoService;
import com.restauorder.service.EmpresaService;
import com.restauorder.service.SucursalService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.context.i18n.LocaleContextHolder;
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
@RequestMapping("/empleado")
public class EmpleadoController {

    private final EmpleadoService empleadoService;
    private final SucursalService sucursalService;
    private final EmpresaService empresaService;
    private final MessageSource messageSource;

    @InitBinder("empleado")
    public void configurarFormulario(WebDataBinder binder) {
        binder.setAllowedFields(
                "id",
                "sucursal.id",
                "nombre",
                "primerApellido",
                "segundoApellido",
                "identificacion",
                "correo",
                "rol",
                "fechaIngreso",
                "activo"
        );

        binder.registerCustomEditor(
                LocalDate.class,
                new java.beans.PropertyEditorSupport() {

                    @Override
                    public void setAsText(String texto) {
                        if (texto == null || texto.isBlank()) {
                            setValue(null);
                        } else {
                            setValue(LocalDate.parse(texto));
                        }
                    }
                }
        );
    }

    @GetMapping("/listado")
    public String listado(Model model) {

        cargarDatos(model);

        Empleado nuevo = new Empleado();
        if (empresaService.esGerente()) {
            nuevo.setSucursal(sucursalService.getSucursal(empresaService.getSucursalGerenteActualId()).orElse(null));
        }
        model.addAttribute("empleado", nuevo);

        return "empleado/listado";
    }

    @GetMapping("/modificar/{id}")
    public String modificar(
            @PathVariable("id") Integer id,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            Empleado empleado = empleadoService.getEmpleado(id)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El empleado seleccionado no existe."
                    ));

            model.addAttribute("empleado", empleado);
            cargarDatos(model);

            return "empleado/modifica";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/empleado/listado";
        }
    }

    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("empleado") Empleado empleado,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "empleado.error.validacion",
                            "Revise los datos ingresados del empleado."
                    )
            );

            return "redirect:/empleado/listado";
        }

        try {
            empleadoService.save(empleado);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mensaje.actualizado",
                            "El empleado se guardó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al guardar el empleado", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "empleado.error.integridad",
                            "No se pudo guardar el empleado. "
                            + "Revise que el correo no esté repetido "
                            + "y que los datos sean válidos."
                    )
            );

        } catch (Exception e) {
            log.error("Error inesperado al guardar el empleado", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "empleado.error.guardar",
                            "Ocurrió un error al guardar el empleado."
                    )
            );
        }

        return "redirect:/empleado/listado";
    }

    @PostMapping("/eliminar")
    public String eliminar(
            @RequestParam("idEmpleado") Integer idEmpleado,
            RedirectAttributes redirectAttributes) {

        try {
            empleadoService.delete(idEmpleado);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mensaje.eliminado",
                            "El empleado se eliminó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al eliminar el empleado", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    "No se puede eliminar el empleado "
                    + "porque tiene registros asociados."
            );

        } catch (Exception e) {
            log.error("Error inesperado al eliminar el empleado", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "empleado.error.eliminar",
                            "Ocurrió un error al eliminar el empleado."
                    )
            );
        }

        return "redirect:/empleado/listado";
    }

    private void cargarDatos(Model model) {

        model.addAttribute("seccionAdmin", "empleados");
        var empleados = empleadoService.getEmpleados(false);

        model.addAttribute("empleados", empleados);
        model.addAttribute("totalEmpleados", empleados.size());

        var sucursales = sucursalService.getSucursales(false);
        model.addAttribute("sucursales", sucursales);
        if (empresaServiceEsGerente()) {
            model.addAttribute("roles", List.of("MANTENIMIENTO", "COCINA", "MESERO", "CAJERO"));
        } else {
            model.addAttribute("roles", List.of("ADMIN", "GERENTE", "MANTENIMIENTO", "COCINA", "MESERO", "CAJERO"));
        }
    }

    private boolean empresaServiceEsGerente() {
        return empresaService.esGerente();
    }

    private String mensaje(String codigo, String textoPredeterminado) {

        return messageSource.getMessage(
                codigo,
                null,
                textoPredeterminado,
                LocaleContextHolder.getLocale()
        );
    }
}