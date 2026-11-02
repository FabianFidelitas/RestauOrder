package com.restauorder.controller;

import com.restauorder.domain.Empresa;
import com.restauorder.service.EmpresaService;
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
@RequestMapping("/empresa")
public class EmpresaController {

    private final EmpresaService empresaService;
    private final MessageSource messageSource;

    // Permitir solamente los campos del formulario.
    @InitBinder("empresa")
    public void configurarFormulario(WebDataBinder binder) {
        binder.setAllowedFields(
                "id",
                "descripcion",
                "nombreEmpresa",
                "cedulaJuridica",
                "correo",
                "telefono",
                "moneda",
                "activa"
        );
    }

    // Mostrar las empresas y el formulario de registro.
    @GetMapping("/listado")
    public String listado(Model model) {

        cargarDatos(model);

        model.addAttribute("empresa", new Empresa());

        return "empresa/listado";
    }

    // Mostrar el formulario para modificar una empresa.
    @GetMapping("/modificar/{id}")
    public String modificar(
            @PathVariable("id") Integer id,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            Empresa empresa = empresaService.getEmpresa(id)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "La empresa seleccionada no existe."
                    ));

            model.addAttribute("empresa", empresa);
            cargarDatos(model);

            return "empresa/modifica";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/empresa/listado";
        }
    }

    // Registrar o modificar una empresa.
    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("empresa") Empresa empresa,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "empresa.error.validacion",
                            "Revise los datos ingresados de la empresa."
                    )
            );

            return "redirect:/empresa/listado";
        }

        try {
            empresaService.save(empresa);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mensaje.actualizado",
                            "La empresa se guardó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al guardar la empresa", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "empresa.error.integridad",
                            "No se pudo guardar la empresa. "
                            + "Revise que la cédula jurídica no esté repetida "
                            + "y que los datos sean válidos."
                    )
            );

        } catch (Exception e) {
            log.error("Error inesperado al guardar la empresa", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "empresa.error.guardar",
                            "Ocurrió un error al guardar la empresa."
                    )
            );
        }

        return "redirect:/empresa/listado";
    }

    // Eliminar una empresa.
    @PostMapping("/eliminar")
    public String eliminar(
            @RequestParam("idEmpresa") Integer idEmpresa,
            RedirectAttributes redirectAttributes) {

        try {
            empresaService.delete(idEmpresa);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mensaje.eliminado",
                            "La empresa se eliminó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al eliminar la empresa", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    "No se puede eliminar la empresa "
                    + "porque tiene registros asociados."
            );

        } catch (Exception e) {
            log.error("Error inesperado al eliminar la empresa", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "empresa.error.eliminar",
                            "Ocurrió un error al eliminar la empresa."
                    )
            );
        }

        return "redirect:/empresa/listado";
    }

    // Cargar los datos utilizados por las vistas.
    private void cargarDatos(Model model) {

        var empresas = empresaService.getEmpresas(false);

        model.addAttribute("empresas", empresas);
        model.addAttribute("totalEmpresas", empresas.size());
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