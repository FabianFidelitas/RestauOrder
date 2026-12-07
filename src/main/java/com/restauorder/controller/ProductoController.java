package com.restauorder.controller;

import com.restauorder.domain.Producto;
import com.restauorder.service.CategoriaService;
import com.restauorder.service.EmpresaService;
import com.restauorder.service.ProductoService;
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
public class ProductoController {

    private final ProductoService productoService;
    private final CategoriaService categoriaService;
    private final EmpresaService empresaContext;
    private final MessageSource messageSource;

    @InitBinder("producto")
    public void configurarFormulario(WebDataBinder binder) {
        binder.setAllowedFields(
                "id",
                "empresa.id",
                "categoria.id",
                "nombre",
                "descripcion",
                "precio",
                "impuestoPct",
                "activo"
        );
    }

    @GetMapping("/catalogo/imagenes/producto/{id}")
    public ResponseEntity<byte[]> imagen(@PathVariable("id") Integer id) {
        byte[] datos = productoService.obtenerImagen(id);
        return datos == null ? ResponseEntity.notFound().cacheControl(CacheControl.noStore()).build()
                : ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.IMAGE_JPEG).body(datos);
    }

    @GetMapping("/producto/listado")
    public String listado(Model model) {

        cargarDatos(model);

        model.addAttribute("producto", new Producto());

        return "producto/listado";
    }

    @GetMapping("/producto/modificar/{id}")
    public String modificar(
            @PathVariable("id") Integer id,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            Producto producto = productoService.getProducto(id)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El producto seleccionado no existe."
                    ));

            model.addAttribute("producto", producto);
            cargarDatos(model);

            return "producto/modifica";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/producto/listado";
        }
    }

    @PostMapping("/producto/guardar")
    public String guardar(
            @Valid @ModelAttribute("producto") Producto producto,
            BindingResult bindingResult,
            @RequestParam(name = "archivoImagen", required = false) MultipartFile archivoImagen,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "producto.error.validacion",
                            "Revise los datos ingresados del producto."
                    )
            );

            return "redirect:/producto/listado";
        }

        try {
            productoService.save(producto, Validaciones.leerImagen(archivoImagen));

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mensaje.actualizado",
                            "El producto se guardó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al guardar el producto", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "producto.error.integridad",
                            "No se pudo guardar el producto. "
                            + "Revise que el nombre no esté repetido "
                            + "en la empresa y que los datos sean válidos."
                    )
            );

        } catch (Exception e) {
            log.error("Error inesperado al guardar el producto", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "producto.error.guardar",
                            "Ocurrió un error al guardar el producto."
                    )
            );
        }

        return "redirect:/producto/listado";
    }

    @PostMapping("/producto/eliminar")
    public String eliminar(
            @RequestParam("idProducto") Integer idProducto,
            RedirectAttributes redirectAttributes) {

        try {
            productoService.delete(idProducto);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mensaje.eliminado",
                            "El producto se eliminó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al eliminar el producto", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    "No se puede eliminar el producto "
                    + "porque tiene registros asociados."
            );

        } catch (Exception e) {
            log.error("Error inesperado al eliminar el producto", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "producto.error.eliminar",
                            "Ocurrió un error al eliminar el producto."
                    )
            );
        }

        return "redirect:/producto/listado";
    }

    private void cargarDatos(Model model) {
        model.addAttribute("seccionAdmin", "productos");

        var productos = productoService.getProductos(false);

        model.addAttribute("productos", productos);
        model.addAttribute("totalProductos", productos.size());

        model.addAttribute(
                "categorias",
                categoriaService.getCategorias()
        );

        model.addAttribute(
                "empresas",
                java.util.List.of(empresaContext.getEmpresaActualOptional().orElseThrow())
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