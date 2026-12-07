package com.restauorder.controller;

import com.restauorder.domain.Categoria;
import com.restauorder.service.CategoriaService;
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
@RequestMapping("/categoria")
public class CategoriaController {

    private final CategoriaService categoriaService;
    private final EmpresaService empresaContext;
    private final MessageSource messageSource;

    // Permitir solamente los campos del formulario.
    @InitBinder("categoria")
    public void configurarFormulario(WebDataBinder binder) {
        binder.setAllowedFields(
                "id",
                "empresa.id",
                "nombre",
                "descripcion"
        );
    }

    // Mostrar las categorías y el formulario de registro.
    @GetMapping("/listado")
    public String listado(Model model) {
        cargarDatos(model);
        model.addAttribute("categoria", new Categoria());
        return "categoria/listado";
    }

    // Mostrar el formulario para modificar una categoría.
    @GetMapping("/modificar/{id}")
    public String modificar(
            @PathVariable("id") Integer id,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            Categoria categoria = categoriaService.getCategoria(id)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "La categoría seleccionada no existe."
                    ));

            model.addAttribute("categoria", categoria);
            cargarDatos(model);
            return "categoria/modifica";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );
            return "redirect:/categoria/listado";
        }
    }

    // Registrar o modificar una categoría.
    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("categoria") Categoria categoria,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "categoria.error.validacion",
                            "Revise los datos ingresados de la categoría."
                    )
            );
            return "redirect:/categoria/listado";
        }

        try {
            categoriaService.save(categoria);
            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mensaje.actualizado",
                            "La categoría se guardó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al guardar la categoría", e);
            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "categoria.error.integridad",
                            "No se pudo guardar la categoría. "
                            + "Revise que el nombre no esté repetido "
                            + "en la empresa y que los datos sean válidos."
                    )
            );

        } catch (Exception e) {
            log.error("Error inesperado al guardar la categoría", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "categoria.error.guardar",
                            "Ocurrió un error al guardar la categoría."
                    )
            );
        }

        return "redirect:/categoria/listado";
    }

    // Eliminar una categoría.
    @PostMapping("/eliminar")
    public String eliminar(
            @RequestParam("idCategoria") Integer idCategoria,
            RedirectAttributes redirectAttributes) {

        try {
            categoriaService.delete(idCategoria);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mensaje.eliminado",
                            "La categoría se eliminó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al eliminar la categoría", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    "No se puede eliminar la categoría "
                    + "porque tiene registros asociados."
            );

        } catch (Exception e) {
            log.error("Error inesperado al eliminar la categoría", e);
            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "categoria.error.eliminar",
                            "Ocurrió un error al eliminar la categoría."
                    )
            );
        }

        return "redirect:/categoria/listado";
    }

    // Cargar los datos utilizados por las vistas.
    private void cargarDatos(Model model) {
        model.addAttribute("seccionAdmin", "categorias");
        var categorias = categoriaService.getCategorias();
        model.addAttribute("categorias", categorias);
        model.addAttribute("totalCategorias", categorias.size());
        model.addAttribute("empresas",java.util.List.of(empresaContext.getEmpresaActualOptional().orElseThrow())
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