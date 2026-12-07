package com.restauorder.controller;

import com.restauorder.service.MantenimientoService;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/mantenimiento")
@Slf4j
public class MantenimientoController {

    private final MessageSource mensajes;

    private final MantenimientoService mantenimientoService;

    private void preparar(Model model, String seccion) {
        model.addAttribute("seccionMantenimiento", seccion);
    }

    @GetMapping({"", "/"})
    public String inicio(org.springframework.security.core.Authentication usuario) {
        boolean direccion = usuario.getAuthorities().stream().anyMatch(a ->
                "ROLE_ADMIN".equals(a.getAuthority()) || "ROLE_GERENTE".equals(a.getAuthority()));
        return direccion ? "redirect:/mantenimiento/estado" : "redirect:/mantenimiento/personal";
    }

    @GetMapping("/personal")
    public String personal(@RequestParam(defaultValue = "false") boolean historico, Model model) {
        preparar(model, "personal");
        model.addAttribute("sucursalTrabajo", mantenimientoService.sucursalDeTrabajo());
        model.addAttribute("historico", historico);
        model.addAttribute("avance", mantenimientoService.avanceTareas(historico));
        model.addAttribute("resumen", mantenimientoService.obtenerResumenPersonal());
        return "mantenimiento/personal";
    }

    @GetMapping("/estado")
    public String estado(Model model) {
        preparar(model, "estado");
        model.addAttribute("sucursalTrabajo", mantenimientoService.sucursalDeTrabajo());
        model.addAttribute("empresa", mantenimientoService.obtenerIndicadoresEmpresa());
        return "mantenimiento/estado";
    }

    @GetMapping("/incidencias")
    public String incidencias(Model model) {
        preparar(model, "incidencias");
        model.addAttribute("incidencias", mantenimientoService.listarIncidencias());
        return "mantenimiento/incidencias";
    }

    @GetMapping("/actualizaciones")
    public String actualizaciones(Model model) {
        preparar(model, "actualizaciones");
        model.addAttribute("actualizaciones", mantenimientoService.listarActualizaciones());
        return "mantenimiento/actualizaciones";
    }

    @GetMapping("/rendimiento")
    public String rendimiento(Model model) {
        preparar(model, "rendimiento");
        model.addAttribute("empresa", mantenimientoService.obtenerIndicadoresEmpresa());
        return "mantenimiento/rendimiento";
    }

    @GetMapping("/tareas")
    public String tareas(Model model) {
        preparar(model, "tareas");
        model.addAttribute("responsables", mantenimientoService.responsablesDisponibles());
        model.addAttribute("tareas", mantenimientoService.listarTareas());
        return "mantenimiento/tareas";
    }

    private String ejecutar(Runnable accion, RedirectAttributes attrs, String destino) {
        try {
            accion.run();
            attrs.addFlashAttribute("mensajeMantenimiento", mensajes.getMessage("aviso.cambios.guardados.correctamente", null, LocaleContextHolder.getLocale()));
        } catch (IllegalArgumentException ex) {
            attrs.addFlashAttribute("errorMantenimiento", ex.getMessage());
        } catch (DataAccessException ex) {
            log.error("Error al guardar cambios de mantenimiento", ex);
            attrs.addFlashAttribute("errorMantenimiento", mensajes.getMessage("aviso.no.se.pudo.guardar.en.la.base.de.datos.verifica.las.tablas", null, LocaleContextHolder.getLocale()));
        }
        return "redirect:/mantenimiento/" + destino;
    }

    @PostMapping("/incidencias/nueva")
    public String nuevaIncidencia(@RequestParam String titulo,
            @RequestParam(required = false) String descripcion, @RequestParam String severidad,
            RedirectAttributes attrs) {
        return ejecutar(() -> mantenimientoService.crearIncidencia(titulo, descripcion, severidad), attrs, "incidencias");
    }

    @PostMapping("/incidencias/{id}/estado")
    public String cambiarIncidencia(@PathVariable Integer id, @RequestParam String estado,
            RedirectAttributes attrs) {
        return ejecutar(() -> mantenimientoService.cambiarEstadoIncidencia(id, estado), attrs, "incidencias");
    }

    @PostMapping("/tareas/nueva")
    public String nuevaTarea(@RequestParam String titulo,
            @RequestParam(required = false) String descripcion, @RequestParam String prioridad,
            @RequestParam Integer responsableId, @RequestParam String frecuencia, RedirectAttributes attrs) {
        return ejecutar(() -> mantenimientoService.crearTarea(titulo, descripcion, prioridad, responsableId, frecuencia), attrs, "tareas");
    }

    @PostMapping("/tareas/{id}/estado")
    public String completarTarea(@PathVariable Integer id, @RequestParam boolean completada,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) java.time.LocalDate periodo,
            RedirectAttributes attrs) {
        return ejecutar(() -> mantenimientoService.completarTarea(id, completada, periodo), attrs, "tareas");
    }

    @PostMapping("/actualizaciones/nueva")
    public String nuevaActualizacion(@RequestParam String titulo,
            @RequestParam(required = false) String descripcion,
            @RequestParam(required = false) String version,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            LocalDateTime programadaPara, RedirectAttributes attrs) {
        return ejecutar(() -> mantenimientoService.crearActualizacion(titulo, descripcion, version, programadaPara), attrs, "actualizaciones");
    }

    @PostMapping("/actualizaciones/{id}/estado")
    public String cambiarActualizacion(@PathVariable Integer id, @RequestParam String estado,
            RedirectAttributes attrs) {
        return ejecutar(() -> mantenimientoService.cambiarEstadoActualizacion(id, estado), attrs, "actualizaciones");
    }
}