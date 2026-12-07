package com.restauorder.controller;

import com.restauorder.domain.Sucursal;
import com.restauorder.service.EmpresaService;
import com.restauorder.service.SucursalService;
import jakarta.validation.Valid;
import java.beans.PropertyEditorSupport;
import java.time.LocalTime;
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
@RequestMapping("/sucursal")
public class SucursalController {

    private final SucursalService sucursalService;
    private final EmpresaService empresaContext;
    private final MessageSource messageSource;

    // Permitir solamente los campos del formulario.
    @InitBinder("sucursal")
    public void configurarFormulario(WebDataBinder binder) {
        binder.setAllowedFields(
                "id",
                "empresa.id",
                "nombre",
                "direccion",
                "telefono",
                "horaApertura",
                "horaCierre",
                "activa"
        );

        // Interpretar las horas enviadas por el formulario.
        binder.registerCustomEditor(
                LocalTime.class,
                new PropertyEditorSupport() {

                    @Override
                    public void setAsText(String texto) {
                        if (texto == null || texto.isBlank()) {
                            setValue(null);
                        } else {
                            setValue(LocalTime.parse(texto.trim()));
                        }
                    }
                }
        );
    }

    // Mostrar las sucursales y el formulario de registro.
    @GetMapping("/listado")
    public String listado(Model model) {

        cargarDatos(model);

        if (empresaContext.esGerente()) {
            Sucursal actual = sucursalService.getSucursal(empresaContext.getSucursalGerenteActualId())
                    .orElseThrow(() -> new IllegalStateException("No se encontró la sucursal seleccionada."));
            model.addAttribute("sucursal", actual);
        } else {
            model.addAttribute("sucursal", new Sucursal());
        }

        return "sucursal/listado";
    }

    // Mostrar el formulario para modificar una sucursal.
    @GetMapping("/modificar/{id}")
    public String modificar(
            @PathVariable("id") Integer id,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            Sucursal sucursal = sucursalService.getSucursal(id)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "La sucursal seleccionada no existe."
                    ));

            model.addAttribute("sucursal", sucursal);
            cargarDatos(model);

            return "sucursal/modifica";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/sucursal/listado";
        }
    }

    // Registrar o modificar una sucursal.
    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("sucursal") Sucursal sucursal,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "sucursal.error.validacion",
                            "Revise los datos y horarios de la sucursal."
                    )
            );

            return "redirect:/sucursal/listado";
        }

        try {
            sucursalService.save(sucursal);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mensaje.actualizado",
                            "La sucursal se guardó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al guardar la sucursal", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "sucursal.error.integridad",
                            "No se pudo guardar la sucursal. "
                            + "Revise los datos y la empresa seleccionada."
                    )
            );

        } catch (Exception e) {
            log.error("Error inesperado al guardar la sucursal", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "sucursal.error.guardar",
                            "Ocurrió un error al guardar la sucursal."
                    )
            );
        }

        return "redirect:/sucursal/listado";
    }

    // Eliminar una sucursal.
    @PostMapping("/eliminar")
    public String eliminar(
            @RequestParam("idSucursal") Integer idSucursal,
            RedirectAttributes redirectAttributes) {

        try {
            sucursalService.delete(idSucursal);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mensaje.eliminado",
                            "La sucursal se eliminó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al eliminar la sucursal", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    "No se puede eliminar la sucursal "
                    + "porque tiene registros asociados."
            );

        } catch (Exception e) {
            log.error("Error inesperado al eliminar la sucursal", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "sucursal.error.eliminar",
                            "Ocurrió un error al eliminar la sucursal."
                    )
            );
        }

        return "redirect:/sucursal/listado";
    }

    // Cargar los datos utilizados por las vistas.
    private void cargarDatos(Model model) {
        model.addAttribute("seccionAdmin", "sucursales");

        var sucursales = sucursalService.getSucursales(false);

        model.addAttribute("sucursales", sucursales);
        model.addAttribute("totalSucursales", sucursales.size());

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