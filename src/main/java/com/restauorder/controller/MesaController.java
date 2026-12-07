package com.restauorder.controller;

import com.restauorder.domain.Mesa;
import com.restauorder.service.MesaService;
import com.restauorder.service.SucursalService;
import jakarta.validation.Valid;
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
@RequestMapping("/mesa")
public class MesaController {

    private final MesaService mesaService;
    private final SucursalService sucursalService;
    private final MessageSource messageSource;

    @InitBinder("mesa")
    public void configurarFormulario(WebDataBinder binder) {
        binder.setAllowedFields(
                "id",
                "sucursal.id",
                "numero",
                "capacidad",
                "estado"
        );
    }

    @GetMapping("/listado")
    public String listado(Model model) {

        cargarDatos(model);

        Mesa nueva = new Mesa();
        var sucursalesDisponibles = sucursalService.getSucursales(false);
        if (!sucursalesDisponibles.isEmpty()) {
            nueva.setSucursal(sucursalesDisponibles.get(0));
        }
        model.addAttribute("mesa", nueva);

        return "mesa/listado";
    }

    @GetMapping("/modificar/{id}")
    public String modificar(
            @PathVariable("id") Integer id,
            Model model,
            RedirectAttributes redirectAttributes) {

        try {
            Mesa mesa = mesaService.getMesa(id);

            model.addAttribute("mesa", mesa);
            cargarDatos(model);

            return "mesa/modifica";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/mesa/listado";
        }
    }

    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("mesa") Mesa mesa,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "mesa.error.validacion",
                            "Revise los datos ingresados de la mesa."
                    )
            );

            return "redirect:/mesa/listado";
        }

        try {
            mesaService.save(mesa);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mensaje.actualizado",
                            "La mesa se guardó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al guardar la mesa", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "mesa.error.integridad",
                            "No se pudo guardar la mesa. "
                            + "Revise que su número no esté repetido "
                            + "en la sucursal y que los datos sean válidos."
                    )
            );

        } catch (Exception e) {
            log.error("Error inesperado al guardar la mesa", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "mesa.error.guardar",
                            "Ocurrió un error al guardar la mesa."
                    )
            );
        }

        return "redirect:/mesa/listado";
    }

    @PostMapping("/cambiarEstado")
    public String cambiarEstado(
            @RequestParam("idMesa") Integer idMesa,
            @RequestParam("estado") String estado,
            RedirectAttributes redirectAttributes) {

        try {
            mesaService.cambiarEstado(idMesa, estado);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mesa.estado.actualizado",
                            "El estado de la mesa se actualizó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (Exception e) {
            log.error("Error inesperado al cambiar el estado de la mesa", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "mesa.error.estado",
                            "Ocurrió un error al cambiar el estado de la mesa."
                    )
            );
        }

        return "redirect:/mesa/listado";
    }

    @PostMapping("/desactivar")
    public String desactivar(
            @RequestParam("idMesa") Integer idMesa,
            RedirectAttributes redirectAttributes) {

        try {
            mesaService.desactivarMesa(idMesa);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mesa.desactivada",
                            "La mesa se desactivó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (Exception e) {
            log.error("Error inesperado al desactivar la mesa", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "mesa.error.desactivar",
                            "Ocurrió un error al desactivar la mesa."
                    )
            );
        }

        return "redirect:/mesa/listado";
    }

    private void cargarDatos(Model model) {
        model.addAttribute("seccionAdmin", "mesas");

        var mesas = mesaService.getMesas();

        model.addAttribute("mesas", mesas);
        model.addAttribute("totalMesas", mesas.size());

        model.addAttribute(
                "sucursales",
                sucursalService.getSucursales(false)
        );

        model.addAttribute(
                "estados",
                List.of(
                        "DISPONIBLE",
                        "OCUPADA",
                        "RESERVADA",
                        "INACTIVA"
                )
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