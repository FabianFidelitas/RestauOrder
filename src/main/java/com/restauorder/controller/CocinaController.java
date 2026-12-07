package com.restauorder.controller;

import com.restauorder.domain.Inventario;
import com.restauorder.domain.Sucursal;
import com.restauorder.service.MenuService;
import com.restauorder.service.EmpresaService;
import com.restauorder.service.SucursalService;
import com.restauorder.service.CocinaService;
import com.restauorder.service.InventarioService;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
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

    private final MenuService menuService;
    private final SucursalService sucursalService;

    private final CocinaService cocinaService;
    private final InventarioService inventarioService;
    private final EmpresaService empresaService;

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
        List<Inventario> inventarios = obtenerInventarioSucursal(sucursal);
        model.addAttribute("totalProductosAlmacen", inventarios.size());
        model.addAttribute("productosBajoStock", inventarios.stream()
                .filter(i -> i.getExistencias() != null && i.getStockMinimo() != null
                        && i.getExistencias() <= i.getStockMinimo())
                .count());
        model.addAttribute("productosAgotados", inventarios.stream()
                .filter(i -> i.getExistencias() != null && i.getExistencias() == 0)
                .count());
        int hora = LocalTime.now(ZoneId.of("America/Costa_Rica")).getHour();
        model.addAttribute("saludo", hora < 12 ? "Buenos días" : hora < 18 ? "Buenas tardes" : "Buenas noches");
        return "cocina/inicio";
    }

    @GetMapping({"/recetas", "/menu-recetas"})
    public String mostrarRecetas(@RequestParam(required = false) Integer sucursalId, Model model) {
        Sucursal sucursal = cargarContexto(sucursalId, "recetas", model);
        var catalogo = menuService.obtenerCatalogo(sucursal);
        model.addAttribute("categorias", catalogo.categorias());
        model.addAttribute("productos", catalogo.productos());
        model.addAttribute("existencias", catalogo.existencias());
        return "cocina/recetas";
    }

    /** Consulta de solo lectura del almacén de la sucursal asignada a Cocina. */
    @GetMapping("/inventario")
    public String mostrarInventario(@RequestParam(required = false) Integer sucursalId, Model model) {
        Sucursal sucursal = cargarContexto(sucursalId, "inventario", model);
        List<Inventario> inventarios = obtenerInventarioSucursal(sucursal);
        model.addAttribute("inventarios", inventarios);
        model.addAttribute("totalProductosAlmacen", inventarios.size());
        model.addAttribute("productosBajoStock", inventarios.stream()
                .filter(i -> i.getExistencias() != null && i.getStockMinimo() != null
                        && i.getExistencias() <= i.getStockMinimo())
                .count());
        model.addAttribute("productosAgotados", inventarios.stream()
                .filter(i -> i.getExistencias() != null && i.getExistencias() == 0)
                .count());
        return "cocina/inventario";
    }

    private List<Inventario> obtenerInventarioSucursal(Sucursal sucursal) {
        if (sucursal == null) {
            return List.of();
        }
        // La sucursal del personal de Cocina se valida en el servidor,
        // aunque alguien intente modificar el parámetro de la URL.
        empresaService.validarSucursalCocina(sucursal.getId());
        return inventarioService.getInventarioPorSucursal(sucursal.getId());
    }

    /**
     * ADMIN puede escoger cualquier sucursal activa de la empresa seleccionada.
     * Los demás usuarios autorizados a Cocina quedan fijos a la sucursal de su empleado.
     */
    private Sucursal cargarContexto(Integer sucursalId, String seccion, Model model) {
        boolean puedeCambiarSucursal = empresaService.esAdministrador();
        List<Sucursal> sucursales;
        Sucursal seleccionada;

        if (puedeCambiarSucursal) {
            sucursales = sucursalService.getSucursales(true);
            seleccionada = sucursalService.seleccionarActiva(sucursales, sucursalId);
        } else if (empresaService.esGerente()) {
            // Gerencia navega Cocina sobre la sucursal elegida en su sesión.
            seleccionada = empresaService.getSucursalGerenteActualOptional().orElse(null);
            sucursales = seleccionada == null ? List.of() : List.of(seleccionada);
        } else {
            seleccionada = empresaService.getSucursalAsignadaAlUsuarioOptional().orElse(null);
            sucursales = seleccionada == null ? List.of() : List.of(seleccionada);
        }

        model.addAttribute("puedeCambiarSucursal", puedeCambiarSucursal);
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
        } catch (AccessDeniedException e) {
            redirectAttributes.addFlashAttribute("errorCocina", e.getMessage());
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorCocina", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            log.warn("No se pudo actualizar el pedido {} por un problema de integridad", idPedido, e);
            redirectAttributes.addFlashAttribute("errorCocina", "No se pudo actualizar el pedido. Revisa el inventario.");
        } catch (Exception e) {
            log.error("Error inesperado al actualizar pedido de cocina", e);
            redirectAttributes.addFlashAttribute("errorCocina", "Ocurrió un error al cambiar el estado.");
        }
        Integer sucursalDestino = empresaService.esAdministrador()
                ? sucursalId
                : empresaService.esGerente()
                        ? empresaService.getSucursalGerenteActualOptional().map(Sucursal::getId).orElse(null)
                        : empresaService.getSucursalAsignadaAlUsuarioOptional().map(Sucursal::getId).orElse(null);
        return sucursalDestino == null
                ? "redirect:/cocina/tablero"
                : "redirect:/cocina/tablero?sucursalId=" + sucursalDestino;
    }
}
