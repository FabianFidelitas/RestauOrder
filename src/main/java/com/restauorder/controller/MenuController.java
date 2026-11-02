package com.restauorder.controller;

import com.restauorder.domain.Inventario;
import com.restauorder.domain.Sucursal;
import com.restauorder.repository.CategoriaRepository;
import com.restauorder.repository.InventarioRepository;
import com.restauorder.repository.ProductoRepository;
import com.restauorder.repository.SucursalRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/menu")
public class MenuController {

    private final SucursalRepository sucursalRepository;
    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;
    private final InventarioRepository inventarioRepository;

    public MenuController(SucursalRepository sucursalRepository,
                          ProductoRepository productoRepository,
                          CategoriaRepository categoriaRepository,
                          InventarioRepository inventarioRepository) {
        this.sucursalRepository = sucursalRepository;
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
        this.inventarioRepository = inventarioRepository;
    }

    @GetMapping({"", "/", "/menu"})
    public String mostrarMenu(@RequestParam(required = false) Integer sucursalId,
                              Model model) {
        List<Sucursal> sucursales = sucursalRepository.findByActivaTrue();
        Sucursal actual = sucursales.stream()
                .filter(s -> s.getId().equals(sucursalId))
                .findFirst()
                .orElse(sucursales.isEmpty() ? null : sucursales.get(0));

        model.addAttribute("sucursales", sucursales);
        model.addAttribute("sucursal", actual);

        ZoneId zona = ZoneId.of("America/Costa_Rica");
        LocalDate hoy = LocalDate.now(zona);
        LocalTime ahora = LocalTime.now(zona);
        DateTimeFormatter fechaFormato = DateTimeFormatter.ofPattern("EEEE, d 'de' MMMM", new Locale("es", "CR"));
        String fecha = hoy.format(fechaFormato);
        model.addAttribute("fechaActual", Character.toUpperCase(fecha.charAt(0)) + fecha.substring(1));
        model.addAttribute("abierta", actual != null && estaAbierta(actual, ahora));

        if (actual == null) {
            model.addAttribute("categorias", Collections.emptyList());
            model.addAttribute("productos", Collections.emptyList());
            model.addAttribute("existencias", Collections.emptyMap());
            return "menu/menu";
        }

        Integer empresaId = actual.getEmpresa().getId();
        model.addAttribute("categorias", categoriaRepository.findByEmpresa_Id(empresaId));
        model.addAttribute("productos", productoRepository.findByEmpresa_IdAndActivoTrue(empresaId));

        Map<Integer, Integer> existencias = new HashMap<>();
        for (Inventario inventario : inventarioRepository.findBySucursal_Id(actual.getId())) {
            existencias.put(inventario.getProducto().getId(), inventario.getExistencias());
        }
        model.addAttribute("existencias", existencias);
        return "menu/menu";
    }

    private boolean estaAbierta(Sucursal sucursal, LocalTime ahora) {
        LocalTime apertura = sucursal.getHoraApertura();
        LocalTime cierre = sucursal.getHoraCierre();
        if (apertura == null || cierre == null) return false;
        if (apertura.equals(cierre)) return true;
        if (apertura.isBefore(cierre)) {
            return !ahora.isBefore(apertura) && ahora.isBefore(cierre);
        }
        // Permitir horarios que cruzan la medianoche.
        return !ahora.isBefore(apertura) || ahora.isBefore(cierre);
    }
}
