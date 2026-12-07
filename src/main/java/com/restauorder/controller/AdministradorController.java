package com.restauorder.controller;

import com.restauorder.domain.Empresa;
import com.restauorder.domain.Pedido;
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
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Panel principal y selector de empresa para usuarios ADMIN. */
@Controller
@RequestMapping("/administrador")
@RequiredArgsConstructor
public class AdministradorController {

    private final EmpresaService empresaContext;
    private final UsuarioService usuarioService;
    private final EmpleadoService empleadoService;
    private final SucursalService sucursalService;
    private final ProductoService productoService;
    private final ClienteService clienteService;
    private final PedidoService pedidoService;
    private final MesaService mesaService;

    @GetMapping("/seleccionar-empresa")
    public String seleccionarEmpresa(Model model, Authentication cuenta) {
        model.addAttribute("empresasDisponibles", empresaContext.getEmpresasActivas());
        model.addAttribute("correoAdministrador", cuenta == null ? "Administrador" : cuenta.getName());
        model.addAttribute("empresaActual", empresaContext.getEmpresaActualOptional().orElse(null));
        return "administrador/seleccionar-empresa";
    }

    @PostMapping("/empresa/seleccionar")
    public String confirmarEmpresa(@RequestParam Integer empresaId,
            RedirectAttributes redirectAttributes) {
        try {
            empresaContext.seleccionarEmpresa(empresaId);
            redirectAttributes.addFlashAttribute("todoOk", "Empresa seleccionada. Ahora administra únicamente sus datos.");
            return "redirect:/administrador/inicio";
        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/administrador/seleccionar-empresa";
        }
    }


    /**
     * Vista propia del administrador para supervisar pedidos de todas las
     * sucursales de la empresa seleccionada. Gerente y roles operativos
     * continúan utilizando /pedido/listado.
     */
    @GetMapping("/pedidos")
    public String pedidos(
            @RequestParam(value = "estado", required = false) String estado,
            @RequestParam(value = "sucursalId", required = false) Integer sucursalId,
            Model model,
            RedirectAttributes redirectAttributes) {
        try {
            String estadoFiltro = estado == null || estado.isBlank() ? null : estado.trim();

            List<Pedido> pedidos = estadoFiltro == null
                    ? pedidoService.getPedidos()
                    : pedidoService.getPedidosPorEmpresaYEstado(
                            empresaContext.getEmpresaIdActual(), estadoFiltro);

            if (sucursalId != null) {
                // Valida que la sucursal pertenezca a la empresa actualmente seleccionada.
                sucursalService.getSucursal(sucursalId).orElseThrow(() ->
                        new IllegalArgumentException("La sucursal seleccionada no pertenece a la empresa activa."));
                pedidos = pedidos.stream()
                        .filter(p -> p.getSucursal() != null
                                && sucursalId.equals(p.getSucursal().getId()))
                        .toList();
            }

            pedidos = pedidos.stream()
                    .sorted(Comparator.comparing(Pedido::getFechaHora,
                            Comparator.nullsLast(Comparator.reverseOrder())))
                    .toList();

            model.addAttribute("seccionAdmin", "pedidos");
            model.addAttribute("pedidos", pedidos);
            model.addAttribute("sucursalesPedido", sucursalService.getSucursales(false));
            model.addAttribute("estadoSeleccionado", estadoFiltro);
            model.addAttribute("sucursalSeleccionadaId", sucursalId);
            model.addAttribute("totalPedidos", pedidos.size());
            model.addAttribute("pedidosPendientes", pedidos.stream()
                    .filter(p -> "PENDIENTE".equals(p.getEstado())).count());
            model.addAttribute("pedidosPreparacion", pedidos.stream()
                    .filter(p -> "EN_PREPARACION".equals(p.getEstado())).count());
            model.addAttribute("pedidosListos", pedidos.stream()
                    .filter(p -> "LISTO".equals(p.getEstado())).count());
            model.addAttribute("pedidosEntregados", pedidos.stream()
                    .filter(p -> "ENTREGADO".equals(p.getEstado())).count());
            model.addAttribute("estadosFiltro", List.of(
                    "PENDIENTE", "EN_PREPARACION", "LISTO", "ENTREGADO", "PAGADO", "CANCELADO"));
            return "administrador/pedidos";

        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/administrador/pedidos";
        }
    }

    /** Actualiza el estado de un pedido desde la vista exclusiva del administrador. */
    @PostMapping("/pedidos/cambiar-estado")
    public String cambiarEstadoPedido(
            @RequestParam("idPedido") Integer idPedido,
            @RequestParam("nuevoEstado") String nuevoEstado,
            @RequestParam(value = "estadoFiltro", required = false) String estadoFiltro,
            @RequestParam(value = "sucursalFiltro", required = false) Integer sucursalFiltro,
            RedirectAttributes redirectAttributes) {
        try {
            pedidoService.cambiarEstado(idPedido, nuevoEstado);
            redirectAttributes.addFlashAttribute("todoOk",
                    "El estado del pedido se actualizó correctamente.");
        } catch (IllegalArgumentException | IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }

        if (estadoFiltro != null && !estadoFiltro.isBlank()) {
            redirectAttributes.addAttribute("estado", estadoFiltro);
        }
        if (sucursalFiltro != null) {
            redirectAttributes.addAttribute("sucursalId", sucursalFiltro);
        }
        return "redirect:/administrador/pedidos";
    }

    @GetMapping({"", "/", "/inicio"})
    public String inicio(Model model, Authentication cuenta) {
        Integer empresaId = empresaContext.getEmpresaIdActual();
        List<?> usuarios = usuarioService.getUsuarios(false);
        var empleados = empleadoService.getEmpleados(false);
        var sucursales = sucursalService.getSucursales(false);
        var productos = productoService.getProductos(false);
        var clientes = clienteService.getClientes();
        var pedidos = pedidoService.getPedidos();
        var mesas = mesaService.getMesas();

        model.addAttribute("seccionAdmin", "inicio");
        model.addAttribute("correoAdministrador", cuenta == null ? "Administrador" : cuenta.getName());
        model.addAttribute("totalUsuarios", usuarios.size());
        model.addAttribute("usuariosActivos", usuarioService.getUsuarios(true).size());
        model.addAttribute("totalEmpleados", empleados.size());
        model.addAttribute("empleadosActivos", empleados.stream().filter(e -> e.isActivo()).count());
        model.addAttribute("totalSucursales", sucursales.size());
        model.addAttribute("sucursalesActivas", sucursales.stream().filter(s -> s.isActiva()).count());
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
