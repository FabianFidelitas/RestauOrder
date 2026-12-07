package com.restauorder.controller;

import com.restauorder.domain.Pedido;
import com.restauorder.domain.DetallePedido;
import com.restauorder.domain.Producto;
import com.restauorder.service.ClienteService;
import com.restauorder.service.EmpleadoService;
import com.restauorder.service.EmpresaService;
import com.restauorder.service.MesaService;
import com.restauorder.service.PedidoService;
import com.restauorder.service.ProductoService;
import com.restauorder.service.SucursalService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.ArrayList;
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
@RequestMapping("/pedido")
public class PedidoController {

    private final PedidoService pedidoService;
    private final EmpresaService empresaService;
    private final SucursalService sucursalService;
    private final EmpleadoService empleadoService;
    private final ClienteService clienteService;
    private final MesaService mesaService;
    private final ProductoService productoService;
    private final MessageSource messageSource;

    // Permitir solamente los datos necesarios para registrar.
    // El servicio asigna precios, totales, fecha y estado.
    @InitBinder("pedido")
    public void configurarFormulario(WebDataBinder binder) {
        binder.setAllowedFields(
                "sucursal.id",
                "empleado.id",
                "cliente.id",
                "mesa.id",
                "tipo",
                "detalles[*].producto.id",
                "detalles[*].cantidad",
                "detalles[*].notas"
        );
    }

    // Mostrar todos los pedidos o filtrar por estado.
    @GetMapping("/listado")
    public String listado(
            @RequestParam(value = "estado", required = false)
            String estado,
            Model model,
            RedirectAttributes redirectAttributes) {

        // ADMIN dispone de una vista administrativa propia, con alcance de empresa.
        if (empresaService.esAdministrador()) {
            return "redirect:/administrador/pedidos";
        }
        if (empresaService.esGerente()) {
            return "redirect:/gerente/pedidos";
        }

        try {
            String estadoFiltro = estado == null ? null : estado.trim();

            var pedidos = estadoFiltro == null || estadoFiltro.isEmpty()
                    ? pedidoService.getPedidos()
                    : pedidoService.getPedidosPorEstado(estadoFiltro);

            model.addAttribute("seccionAdmin", "pedidos");
            model.addAttribute("pedidos", pedidos);
            model.addAttribute("totalPedidos", pedidos.size());
            model.addAttribute("estadoSeleccionado", estadoFiltro);

            // Estados disponibles para filtrar, incluido PAGADO.
            model.addAttribute(
                    "estadosFiltro",
                    List.of(
                            "PENDIENTE",
                            "EN_PREPARACION",
                            "LISTO",
                            "ENTREGADO",
                            "PAGADO",
                            "CANCELADO"
                    )
            );


            return "pedido/listado";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/pedido/listado";
        }
    }

    // Mostrar el formulario para registrar un pedido.
    @GetMapping("/nuevo")
    public String nuevo(Model model) {

        Pedido pedido = new Pedido();
        DetallePedido detalleInicial = new DetallePedido();
        detalleInicial.setProducto(new Producto());
        pedido.setDetalles(new ArrayList<>(List.of(detalleInicial)));
        model.addAttribute("pedido", pedido);
        cargarDatosFormulario(model);

        return "pedido/nuevo";
    }

    // Registrar un pedido con sus productos.
    @PostMapping("/guardar")
    public String guardar(
            @Valid @ModelAttribute("pedido") Pedido pedido,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "pedido.error.validacion",
                            "Revise los datos ingresados del pedido."
                    )
            );

            return "redirect:/pedido/nuevo";
        }

        try {
            pedidoService.registrarPedido(pedido);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "pedido.registrado",
                            "El pedido se registró correctamente."
                    )
            );

            return "redirect:/pedido/listado";

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al registrar el pedido", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "pedido.error.integridad",
                            "No se pudo registrar el pedido. "
                            + "Revise los datos seleccionados."
                    )
            );

        } catch (Exception e) {
            log.error("Error inesperado al registrar el pedido", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "pedido.error.guardar",
                            "Ocurrió un error al registrar el pedido."
                    )
            );
        }

        return "redirect:/pedido/nuevo";
    }

    // Cambiar el estado del pedido.
    @PostMapping("/cambiarEstado")
    public String cambiarEstado(
            @RequestParam("idPedido") Integer idPedido,
            @RequestParam("nuevoEstado") String nuevoEstado,
            RedirectAttributes redirectAttributes) {

        try {
            pedidoService.cambiarEstado(idPedido, nuevoEstado);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "pedido.estado.actualizado",
                            "El estado del pedido se actualizó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al cambiar el estado del pedido", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    "No se pudo actualizar el pedido "
                    + "por un conflicto con sus datos o el inventario."
            );

        } catch (Exception e) {
            log.error("Error inesperado al cambiar el estado del pedido", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "pedido.error.estado",
                            "Ocurrió un error al cambiar el estado del pedido."
                    )
            );
        }

        return "redirect:/pedido/listado";
    }

    // Cancelar un pedido pendiente.
    @PostMapping("/cancelar")
    public String cancelar(
            @RequestParam("idPedido") Integer idPedido,
            RedirectAttributes redirectAttributes) {

        try {
            pedidoService.cambiarEstado(idPedido, "CANCELADO");

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "pedido.cancelado",
                            "El pedido se canceló correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (Exception e) {
            log.error("Error inesperado al cancelar el pedido", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "pedido.error.cancelar",
                            "Ocurrió un error al cancelar el pedido."
                    )
            );
        }

        return "redirect:/pedido/listado";
    }

    // Eliminar un pedido pendiente.
    @PostMapping("/eliminar")
    public String eliminar(
            @RequestParam("idPedido") Integer idPedido,
            RedirectAttributes redirectAttributes) {

        try {
            pedidoService.delete(idPedido);

            redirectAttributes.addFlashAttribute(
                    "todoOk",
                    mensaje(
                            "mensaje.eliminado",
                            "El pedido se eliminó correctamente."
                    )
            );

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

        } catch (DataIntegrityViolationException e) {
            log.error("Error de integridad al eliminar el pedido", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    "No se puede eliminar el pedido "
                    + "porque tiene registros asociados."
            );

        } catch (Exception e) {
            log.error("Error inesperado al eliminar el pedido", e);

            redirectAttributes.addFlashAttribute(
                    "error",
                    mensaje(
                            "pedido.error.eliminar",
                            "Ocurrió un error al eliminar el pedido."
                    )
            );
        }

        return "redirect:/pedido/listado";
    }

    // Cargar las opciones del formulario.
    private void cargarDatosFormulario(Model model) {

        model.addAttribute(
                "sucursales",
                sucursalService.getSucursales(true)
        );

        model.addAttribute(
                "empleados",
                empleadoService.getEmpleados(true)
        );

        model.addAttribute(
                "clientes",
                clienteService.getClientes()
        );

        model.addAttribute(
                "mesas",
                mesaService.getMesas()
        );

        model.addAttribute(
                "productos",
                productoService.getProductos(true)
        );

        model.addAttribute(
                "tipos",
                List.of(
                        "SALON",
                        "LLEVAR",
                        "DOMICILIO"
                )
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