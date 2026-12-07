package com.restauorder.controller;

import com.restauorder.service.ClienteService;
import com.restauorder.service.EmpleadoService;
import com.restauorder.service.EmpresaService;
import com.restauorder.service.MesaService;
import com.restauorder.service.PedidoService;
import com.restauorder.service.ProductoService;
import com.restauorder.service.SucursalService;
import com.restauorder.service.UsuarioService;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/gerente")
@RequiredArgsConstructor
public class GerenteController {

    private final MessageSource mensajes;

    private final EmpresaService empresaService;
    private final UsuarioService usuarioService;
    private final EmpleadoService empleadoService;
    private final SucursalService sucursalService;
    private final ProductoService productoService;
    private final ClienteService clienteService;
    private final PedidoService pedidoService;
    private final MesaService mesaService;

    @GetMapping("/seleccionar-sucursal")
    public String seleccionarSucursal(Model model, Authentication cuenta) {
        model.addAttribute("sucursalesDisponibles", empresaService.getSucursalesDisponiblesGerente());
        model.addAttribute("sucursalActual", empresaService.getSucursalGerenteActualOptional().orElse(null));
        model.addAttribute("correoGerente", cuenta == null ? "Gerente" : cuenta.getName());
        return "gerente/seleccionar-sucursal";
    }

    @PostMapping("/sucursal/seleccionar")
    public String confirmarSucursal(@RequestParam Integer sucursalId,
            RedirectAttributes redirectAttributes) {
        try {
            empresaService.seleccionarSucursalGerente(sucursalId);
            redirectAttributes.addFlashAttribute("todoOk",
                    mensajes.getMessage("aviso.sucursal.seleccionada.ahora.administraras.unicamente.su.op", null, LocaleContextHolder.getLocale()));
            return "redirect:/gerente/inicio";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/gerente/seleccionar-sucursal";
        }
    }

    @GetMapping("/pedidos")
    public String pedidos(@RequestParam(value = "estado", required = false) String estado,
                          Model model, RedirectAttributes redirectAttributes) {
        try {
            String estadoFiltro = estado == null || estado.isBlank() ? null : estado.trim();
            var pedidos = estadoFiltro == null
                    ? pedidoService.getPedidos()
                    : pedidoService.getPedidosPorEstado(estadoFiltro);
            pedidos = pedidos.stream()
                    .sorted(Comparator.comparing(com.restauorder.domain.Pedido::getFechaHora,
                            Comparator.nullsLast(Comparator.reverseOrder())))
                    .toList();

            model.addAttribute("seccionAdmin", "pedidos");
            model.addAttribute("pedidos", pedidos);
            model.addAttribute("estadoSeleccionado", estadoFiltro);
            model.addAttribute("totalPedidos", pedidos.size());
            model.addAttribute("pedidosPendientes", pedidos.stream().filter(p -> "PENDIENTE".equals(p.getEstado())).count());
            model.addAttribute("pedidosPreparacion", pedidos.stream().filter(p -> "EN_PREPARACION".equals(p.getEstado())).count());
            model.addAttribute("pedidosListos", pedidos.stream().filter(p -> "LISTO".equals(p.getEstado())).count());
            model.addAttribute("pedidosEntregados", pedidos.stream().filter(p -> "ENTREGADO".equals(p.getEstado())).count());
            model.addAttribute("estadosFiltro", List.of("PENDIENTE", "EN_PREPARACION", "LISTO", "ENTREGADO", "PAGADO", "CANCELADO"));
            model.addAttribute("sucursalGerentePedidos", empresaService.getSucursalGerenteActualOptional().orElse(null));
            return "gerente/pedidos";
        } catch (IllegalArgumentException | IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/gerente/pedidos";
        }
    }

    @PostMapping("/pedidos/cambiar-estado")
    public String cambiarEstadoPedido(@RequestParam("idPedido") Integer idPedido,
                                      @RequestParam("nuevoEstado") String nuevoEstado,
                                      @RequestParam(value = "estadoFiltro", required = false) String estadoFiltro,
                                      RedirectAttributes redirectAttributes) {
        try {
            pedidoService.cambiarEstado(idPedido, nuevoEstado);
            redirectAttributes.addFlashAttribute("todoOk", mensajes.getMessage("aviso.el.estado.del.pedido.se.actualizo.correctamente", null, LocaleContextHolder.getLocale()));
        } catch (IllegalArgumentException | IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }
        if (estadoFiltro != null && !estadoFiltro.isBlank()) {
            redirectAttributes.addAttribute("estado", estadoFiltro);
        }
        return "redirect:/gerente/pedidos";
    }

    @GetMapping({"", "/", "/inicio"})
    public String inicio(Model model, Authentication cuenta) {
        Integer empresaId = empresaService.getEmpresaIdActual();
        List<?> usuarios = usuarioService.getUsuarios(false);
        var empleados = empleadoService.getEmpleados(false);
        var sucursalActiva = empresaService.getSucursalGerenteActualOptional().orElse(null);
        var productos = productoService.getProductos(false);
        var clientes = clienteService.getClientes();
        var pedidos = pedidoService.getPedidos();
        var mesas = mesaService.getMesas();

        model.addAttribute("seccionAdmin", "inicio");
        model.addAttribute("correoAdministrador", cuenta == null ? "Gerente" : cuenta.getName());
        model.addAttribute("totalUsuarios", usuarios.size());
        model.addAttribute("usuariosActivos", usuarioService.getUsuarios(true).size());
        model.addAttribute("totalEmpleados", empleados.size());
        model.addAttribute("empleadosActivos", empleados.stream().filter(e -> e.isActivo()).count());
        model.addAttribute("totalSucursales", sucursalActiva == null ? 0 : 1);
        model.addAttribute("sucursalesActivas", sucursalActiva == null ? 0 : 1);
        model.addAttribute("sucursalGerenteActual", sucursalActiva);
        model.addAttribute("totalProductos", productos.size());
        model.addAttribute("totalClientes", clientes.size());
        model.addAttribute("totalPedidos", pedidos.size());
        model.addAttribute("totalMesas", mesas.size());
        model.addAttribute("empleadosRecientes", empleados.stream()
                .sorted(Comparator.comparing(e -> e.getId(), Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(5).toList());
        model.addAttribute("usuariosRecientes", usuarios.stream().limit(5).toList());
        model.addAttribute("empresaActualId", empresaId);
        return "administrador/inicio";
    }
}
