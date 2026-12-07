package com.restauorder.controller;

import com.restauorder.domain.DetallePedido;
import com.restauorder.domain.Pedido;
import com.restauorder.domain.Producto;
import com.restauorder.domain.Sucursal;
import com.restauorder.domain.Usuario;
import com.restauorder.repository.UsuarioRepository;
import com.restauorder.service.MenuService;
import com.restauorder.service.PedidoService;
import com.restauorder.service.SucursalService;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.core.Authentication;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Slf4j
@RequiredArgsConstructor
@Controller
@RequestMapping("/menu")
public class MenuController {

    private final MessageSource mensajes;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class MenuPedidoForm {
        private Integer sucursalId;
        private String indicaciones;
        private List<Linea> detalles = new ArrayList<>();

        @Getter
        @Setter
        @NoArgsConstructor
        public static class Linea {
            private Integer productoId;
            private Integer cantidad;
            private String notas;
        }
    }

    private static final ZoneId ZONA = ZoneId.of("America/Costa_Rica");
    private final MenuService menuService;
    private final SucursalService sucursalService;
    private final PedidoService pedidoService;
    private final UsuarioRepository usuarioRepository;

    @GetMapping({"", "/", "/menu"})
    public String mostrarMenu(@RequestParam(required = false) Integer sucursalId,
                              Model model, Authentication authentication) {
        List<Sucursal> sucursales = sucursalService.getSucursales(true);
        Sucursal actual = sucursalService.seleccionarActiva(sucursales, sucursalId);

        model.addAttribute("sucursales", sucursales);
        model.addAttribute("sucursal", actual);
        Usuario cuenta = obtenerCuenta(authentication);
        model.addAttribute("clienteActual", cuenta == null ? null : cuenta.getCliente());

        LocalDate hoy = LocalDate.now(ZONA);
        LocalTime ahora = LocalTime.now(ZONA);
        Locale idioma = LocaleContextHolder.getLocale();
        String patron = "en".equals(idioma.getLanguage()) ? "EEEE, MMMM d" : "EEEE, d 'de' MMMM";
        DateTimeFormatter fechaFormato = DateTimeFormatter.ofPattern(patron, idioma);
        String fecha = hoy.format(fechaFormato);
        model.addAttribute("fechaActual", Character.toUpperCase(fecha.charAt(0)) + fecha.substring(1));
        model.addAttribute("abierta", actual != null && estaAbierta(actual, ahora));

        var catalogo = menuService.obtenerCatalogo(actual);
        model.addAttribute("categorias", catalogo.categorias());
        model.addAttribute("productos", catalogo.productos());
        model.addAttribute("existencias", catalogo.existencias());
        return "menu/menu";
    }

    @GetMapping("/mis-pedidos")
    public String misPedidos(@RequestParam(defaultValue = "todos") String filtro, Model model, Authentication authentication,
                             RedirectAttributes redirectAttributes) {
        Usuario cuenta = obtenerCuenta(authentication);
        if (cuenta == null || cuenta.getCliente() == null) {
            redirectAttributes.addFlashAttribute("errorMenu",
                    mensajes.getMessage("aviso.esta.cuenta.no.tiene.un.perfil.de.cliente.asociado", null, LocaleContextHolder.getLocale()));
            return "redirect:/menu/menu";
        }
        model.addAttribute("clienteActual", cuenta.getCliente());
        var pedidos = pedidoService.getPedidosPorCliente(cuenta.getCliente().getId());
        var enCocina = pedidos.stream().filter(p -> Set.of("PENDIENTE", "EN_PREPARACION", "LISTO").contains(p.getEstado())).toList();
        var entregados = pedidos.stream().filter(p -> Set.of("ENTREGADO", "PAGADO").contains(p.getEstado())).toList();
        String seleccion = Set.of("cocina", "entregados").contains(filtro) ? filtro : "todos";
        model.addAttribute("filtro", seleccion);
        model.addAttribute("total", pedidos.size());
        model.addAttribute("activos", enCocina.size());
        model.addAttribute("completados", entregados.size());
        model.addAttribute("pedidosCliente", switch (seleccion) {
            case "cocina" -> enCocina;
            case "entregados" -> entregados;
            default -> pedidos;
        });
        return "menu/mis-pedidos";
    }

    @PostMapping("/pedido/guardar")
    public String guardarPedido(@ModelAttribute MenuPedidoForm formulario,
                                Authentication authentication,
                                RedirectAttributes redirectAttributes) {
        Integer sucursalId = formulario.getSucursalId();
        try {
            Usuario cuenta = obtenerCuenta(authentication);
            if (cuenta == null || cuenta.getCliente() == null) {
                throw new IllegalStateException("Debes ingresar con una cuenta de cliente para registrar un pedido.");
            }
            if (sucursalId == null) {
                throw new IllegalArgumentException("Selecciona una sucursal antes de confirmar el pedido.");
            }
            if (formulario.getDetalles() == null || formulario.getDetalles().isEmpty()) {
                throw new IllegalArgumentException("Agrega al menos un producto antes de confirmar el pedido.");
            }
            if (formulario.getDetalles().size() > 40) {
                throw new IllegalArgumentException("El pedido supera el máximo de líneas permitido.");
            }
            String indicaciones = formulario.getIndicaciones() == null
                    ? null : formulario.getIndicaciones().trim();
            if (indicaciones != null && indicaciones.length() > 255) {
                throw new IllegalArgumentException("Las indicaciones no pueden superar los 255 caracteres.");
            }

            Pedido pedido = new Pedido();
            Sucursal sucursal = sucursalService.getSucursales(true).stream()
                    .filter(item -> sucursalId.equals(item.getId()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "La sucursal seleccionada no está disponible."));
            if (!estaAbierta(sucursal, LocalTime.now(ZONA))) {
                throw new IllegalStateException(
                        "La sucursal está cerrada. Puedes volver a intentarlo durante su horario de atención.");
            }
            pedido.setSucursal(sucursal);
            pedido.setTipo("LLEVAR");

            List<DetallePedido> detalles = new ArrayList<>();
            Set<Integer> productosIncluidos = new HashSet<>();
            for (MenuPedidoForm.Linea linea : formulario.getDetalles()) {
                if (linea == null || linea.getProductoId() == null || linea.getCantidad() == null) {
                    throw new IllegalArgumentException("Revisa los productos y cantidades del carrito.");
                }
                if (!productosIncluidos.add(linea.getProductoId())) {
                    throw new IllegalArgumentException("El carrito contiene un producto repetido.");
                }
                String notaLinea = linea.getNotas() == null ? null : linea.getNotas().trim();
                if (notaLinea == null || notaLinea.isBlank()) notaLinea = indicaciones;
                else if (indicaciones != null && !indicaciones.isBlank()) notaLinea = notaLinea + " · " + indicaciones;
                if (notaLinea != null && notaLinea.length() > 255) {
                    throw new IllegalArgumentException("Las notas de cada producto no pueden superar los 255 caracteres.");
                }
                Producto producto = new Producto();
                producto.setId(linea.getProductoId());
                DetallePedido detalle = new DetallePedido();
                detalle.setProducto(producto);
                detalle.setCantidad(linea.getCantidad());
                detalle.setNotas(notaLinea);
                detalles.add(detalle);
            }
            pedido.setDetalles(detalles);

            Pedido guardado = pedidoService.registrarPedidoCliente(pedido, cuenta.getCliente());
            redirectAttributes.addFlashAttribute("sucursalConfirmada", sucursalId);
            redirectAttributes.addFlashAttribute("pedidoCreado",
                    mensajes.getMessage("menu.enviado", new Object[]{guardado.getId()}, LocaleContextHolder.getLocale()));
            return "redirect:/menu/mis-pedidos";

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMenu", e.getMessage());
        } catch (DataIntegrityViolationException e) {
            log.warn("No se pudo registrar el pedido desde el menú", e);
            redirectAttributes.addFlashAttribute("errorMenu",
                    mensajes.getMessage("aviso.no.se.pudo.registrar.el.pedido.revisa.que.la.sucursal.y.lo", null, LocaleContextHolder.getLocale()));
        } catch (Exception e) {
            log.error("Error inesperado al registrar pedido desde el menú", e);
            redirectAttributes.addFlashAttribute("errorMenu", mensajes.getMessage("aviso.ocurrio.un.error.al.enviar.el.pedido", null, LocaleContextHolder.getLocale()));
        }
        return "redirect:/menu/menu" + (sucursalId == null ? "" : "?sucursalId=" + sucursalId);
    }

    private Usuario obtenerCuenta(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) return null;
        return usuarioRepository.findOneByCorreo(authentication.getName()).orElse(null);
    }

    private boolean estaAbierta(Sucursal sucursal, LocalTime ahora) {
        LocalTime apertura = sucursal.getHoraApertura();
        LocalTime cierre = sucursal.getHoraCierre();
        if (apertura == null || cierre == null) return false;
        if (apertura.equals(cierre)) return true;
        if (apertura.isBefore(cierre)) return !ahora.isBefore(apertura) && ahora.isBefore(cierre);
        return !ahora.isBefore(apertura) || ahora.isBefore(cierre);
    }
}
