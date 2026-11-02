package com.restauorder.controller;

import com.restauorder.domain.Inventario;
import com.restauorder.domain.Sucursal;
import com.restauorder.repository.CategoriaRepository;
import com.restauorder.repository.InventarioRepository;
import com.restauorder.repository.ProductoRepository;
import com.restauorder.repository.SucursalRepository;
import com.restauorder.service.CocinaService;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Todas las páginas bajo /cocina son vistas INTERNAS del módulo de cocina. */
@Slf4j
@Controller
@RequiredArgsConstructor
@RequestMapping("/cocina")
public class CocinaController {

    private final SucursalRepository sucursalRepository;
    private final CocinaService cocinaService;
    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;
    private final InventarioRepository inventarioRepository;

    @GetMapping({"", "/", "/tablero"})
    public String mostrarTablero(@RequestParam(required = false) Integer sucursalId, Model model) {
        Sucursal sucursal = cargarContexto(sucursalId, "tablero", model);
        model.addAttribute("tablero", cocinaService.obtenerTablero(sucursal == null ? null : sucursal.getId()));
        return "cocina/cocina";
    }

    @GetMapping("/inicio")
    public String mostrarInicio(@RequestParam(required = false) Integer sucursalId, Model model) {
        Sucursal sucursal = cargarContexto(sucursalId, "inicio", model);
        model.addAttribute("resumen", cocinaService.obtenerResumen(sucursal == null ? null : sucursal.getId()));
        int hora = LocalTime.now(ZoneId.of("America/Costa_Rica")).getHour();
        model.addAttribute("saludo", hora < 12 ? "Buenos días" : hora < 18 ? "Buenas tardes" : "Buenas noches");
        return "cocina/inicio";
    }

    @GetMapping({"/recetas", "/menu-recetas"})
    public String mostrarRecetas(@RequestParam(required = false) Integer sucursalId, Model model) {
        Sucursal sucursal = cargarContexto(sucursalId, "recetas", model);
        if (sucursal == null) {
            model.addAttribute("categorias", Collections.emptyList());
            model.addAttribute("productos", Collections.emptyList());
            model.addAttribute("existencias", Collections.emptyMap());
        } else {
            Integer empresaId = sucursal.getEmpresa().getId();
            model.addAttribute("categorias", categoriaRepository.findByEmpresa_Id(empresaId));
            model.addAttribute("productos", productoRepository.findByEmpresa_IdAndActivoTrue(empresaId));
            Map<Integer, Integer> existencias = new HashMap<>();
            for (Inventario item : inventarioRepository.findBySucursal_Id(sucursal.getId())) {
                existencias.put(item.getProducto().getId(), item.getExistencias());
            }
            model.addAttribute("existencias", existencias);
        }
        return "cocina/recetas";
    }

    /** Datos compartidos por las tres vistas; la selección de sucursal permanece en los enlaces. */
    private Sucursal cargarContexto(Integer sucursalId, String seccion, Model model) {
        List<Sucursal> sucursales = sucursalRepository.findByActivaTrue();
        Sucursal seleccionada = sucursales.stream()
                .filter(s -> s.getId().equals(sucursalId))
                .findFirst()
                .orElse(sucursales.isEmpty() ? null : sucursales.get(0));
        model.addAttribute("sucursales", sucursales);
        model.addAttribute("sucursal", seleccionada);
        model.addAttribute("seccionCocina", seccion);
        return seleccionada;
    }

    @PostMapping("/estado")
    public String cambiarEstado(@RequestParam Integer idPedido,
            @RequestParam Integer sucursalId,
            @RequestParam String nuevoEstado,
            RedirectAttributes redirectAttributes) {
        try {
            cocinaService.actualizarEstado(idPedido, sucursalId, nuevoEstado);
            redirectAttributes.addFlashAttribute("mensajeCocina", "Pedido #" + idPedido + " actualizado.");
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorCocina", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            log.warn("No se pudo actualizar el pedido {} por un problema de integridad", idPedido, e);
            redirectAttributes.addFlashAttribute("errorCocina", "No se pudo actualizar el pedido. Revisa el inventario.");
        } catch (Exception e) {
            log.error("Error inesperado al actualizar pedido de cocina", e);
            redirectAttributes.addFlashAttribute("errorCocina", "Ocurrió un error al cambiar el estado.");
        }
        return "redirect:/cocina/tablero?sucursalId=" + sucursalId;
    }
}
