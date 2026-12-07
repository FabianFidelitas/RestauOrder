package com.restauorder.controller;

import com.restauorder.domain.Categoria;
import com.restauorder.service.CategoriaService;
import com.restauorder.service.EmpresaService;
import com.restauorder.service.Validaciones;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;
import jakarta.validation.Valid;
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
public class CategoriaController {

    private final CategoriaService categoriaService;
    private final EmpresaService empresaContext;
    private final MessageSource messageSource;

    @InitBinder("categoria")
    public void configurarFormulario(WebDataBinder binder) {
        binder.setAllowedFields(
                "id",
                "empresa.id",
                "nombre",
                "descripcion"
        );
    }

    @GetMapping("/catalogo/imagenes/categoria/{id}")
    public ResponseEntity<byte[]> imagen(@PathVariable("id") Integer id) {
        byte[] datos = categoriaService.obtenerImagen(id);
        return datos == null ? ResponseEntity.notFound().cacheControl(CacheControl.noStore()).build()
                : ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.IMAGE_JPEG).body(datos);
    }

    @GetMapping("/categoria/listado")
    public String listado(Model model) {
        cargarDatos(model);
        model.addAttribute("categoria", new Categoria());
        return "categoria/listado";
    }

    @GetMapping("/categoria/modificar/{id}")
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

    @PostMapping("/categoria/guardar")
    public String guardar(
            @Valid @ModelAttribute("categoria") Categoria categoria,
            BindingResult bindingResult,
            @RequestParam(name = "archivoImagen", required = false) MultipartFile archivoImagen,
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
            categoriaService.save(categoria, Validaciones.leerImagen(archivoImagen));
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

    @PostMapping("/categoria/eliminar")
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

    private void cargarDatos(Model model) {
        model.addAttribute("seccionAdmin", "categorias");
        var categorias = categoriaService.getCategorias();
        model.addAttribute("categorias", categorias);
        model.addAttribute("totalCategorias", categorias.size());
        model.addAttribute("empresas",java.util.List.of(empresaContext.getEmpresaActualOptional().orElseThrow())
        );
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