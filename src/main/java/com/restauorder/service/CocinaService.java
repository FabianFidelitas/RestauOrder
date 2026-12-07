package com.restauorder.service;

import com.restauorder.domain.DetallePedido;
import com.restauorder.domain.Inventario;
import com.restauorder.domain.Pedido;
import com.restauorder.repository.DetallePedidoRepository;
import com.restauorder.repository.EmpleadoRepository;
import com.restauorder.repository.InventarioRepository;
import com.restauorder.repository.PedidoRepository;
import com.restauorder.repository.SucursalRepository;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Datos REALES del tablero: no crea pedidos de ejemplo ni modifica el esquema. */
@Service
@RequiredArgsConstructor
public class CocinaService {

    private static final ZoneId ZONA = ZoneId.of("America/Costa_Rica");
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final List<String> ESTADOS = Arrays.asList("PENDIENTE", "EN_PREPARACION", "LISTO");

    private final PedidoRepository pedidoRepository;
    private final DetallePedidoRepository detallePedidoRepository;
    private final PedidoService pedidoService;
    private final InventarioRepository inventarioRepository;
    private final EmpleadoRepository empleadoRepository;
    private final SucursalRepository sucursalRepository;
    private final EmpresaService empresaContext;

    @Getter
    @AllArgsConstructor
    public static class Linea {
        private final String nombre;
        private final Integer cantidad;
        private final String notas;
    }

    @Getter
    @AllArgsConstructor
    public static class Tarjeta {
        private final Integer id;
        private final String tipo;
        private final String tipoTexto;
        private final String ubicacion;
        private final String hora;
        private final long epochCreado;
        private final long minutosTranscurridos;
        private final boolean demorado;
        private final List<Linea> lineas;
        private final List<String> notas;
    }

    @Getter
    @AllArgsConstructor
    public static class Tablero {
        private final List<Tarjeta> pendientes;
        private final List<Tarjeta> preparacion;
        private final List<Tarjeta> listos;
        private final int activos;
        private final int demorados;
        private final String actualizado;
    }

    @Transactional(readOnly = true)
    public Tablero obtenerTablero(Integer sucursalId) {
        if (sucursalId == null) {
            return new Tablero(Collections.emptyList(), Collections.emptyList(),
                    Collections.emptyList(), 0, 0, LocalDateTime.now(ZONA).format(HORA));
        }

        validarSucursalEmpresa(sucursalId);
        List<Pedido> pedidos = pedidoRepository
                .findBySucursal_IdAndEstadoInOrderByFechaHoraAsc(sucursalId, ESTADOS);

        // Traer los detalles de TODOS los pedidos activos en una consulta.
        List<Integer> ids = pedidos.stream().map(Pedido::getId).collect(Collectors.toList());
        Map<Integer, List<DetallePedido>> porPedido = new HashMap<>();
        if (!ids.isEmpty()) {
            for (DetallePedido d : detallePedidoRepository.findByPedido_IdIn(ids)) {
                porPedido.computeIfAbsent(d.getPedido().getId(), key -> new ArrayList<>()).add(d);
            }
        }

        LocalDateTime ahora = LocalDateTime.now(ZONA);
        List<Tarjeta> pendientes = new ArrayList<>();
        List<Tarjeta> preparacion = new ArrayList<>();
        List<Tarjeta> listos = new ArrayList<>();
        int demorados = 0;

        for (Pedido p : pedidos) {
            List<Linea> lineas = new ArrayList<>();
            List<String> notas = new ArrayList<>();
            for (DetallePedido d : porPedido.getOrDefault(p.getId(), Collections.emptyList())) {
                String nombre = d.getProducto() != null ? d.getProducto().getNombre() : "Producto no disponible";
                lineas.add(new Linea(nombre, d.getCantidad(), d.getNotas()));
                if (d.getNotas() != null && !d.getNotas().isBlank()
                        && !notas.contains(d.getNotas().trim())) {
                    notas.add(d.getNotas().trim());
                }
            }

            String tipo = p.getTipo();
            String tipoTexto = "SALON".equals(tipo) ? "Local"
                    : "LLEVAR".equals(tipo) ? "Para llevar" : "Delivery";
            String ubicacion = "SALON".equals(tipo) && p.getMesa() != null
                    ? "Mesa " + p.getMesa().getNumero() : tipoTexto;
            LocalDateTime creada = p.getFechaHora();
            long minutos = creada == null ? 0 : Math.max(0, Duration.between(creada, ahora).toMinutes());
            boolean demorado = ("PENDIENTE".equals(p.getEstado()) && minutos >= 10)
                    || ("EN_PREPARACION".equals(p.getEstado()) && minutos >= 20);
            if (demorado) demorados++;
            Tarjeta tarjeta = new Tarjeta(p.getId(), tipo, tipoTexto, ubicacion,
                    creada == null ? "--:--" : creada.format(HORA),
                    creada == null ? 0 : creada.atZone(ZONA).toInstant().toEpochMilli(),
                    minutos, demorado, lineas, notas);
            switch (p.getEstado()) {
                case "PENDIENTE" -> pendientes.add(tarjeta);
                case "EN_PREPARACION" -> preparacion.add(tarjeta);
                case "LISTO" -> listos.add(tarjeta);
                default -> { /* Solo estados activos, ya filtrados por consulta. */ }
            }
        }

        return new Tablero(pendientes, preparacion, listos, pedidos.size(),
                demorados, ahora.format(HORA));
    }

    /** Se usa el flujo y validaciones transaccionales del PedidoService ya existente. */
    public void actualizarEstado(Integer idPedido, Integer sucursalId, String estado) {
        if (!"EN_PREPARACION".equals(estado) && !"LISTO".equals(estado)
                && !"ENTREGADO".equals(estado)) {
            throw new IllegalArgumentException("Estado de cocina no permitido.");
        }
        validarSucursalEmpresa(sucursalId);
        Pedido pedido = pedidoRepository.findByIdAndSucursal_Empresa_Id(
                        idPedido, empresaContext.getEmpresaIdActual())
                .orElseThrow(() -> new IllegalArgumentException("El pedido no existe en la empresa activa."));
        if (sucursalId == null || pedido.getSucursal() == null
                || !sucursalId.equals(pedido.getSucursal().getId())) {
            throw new IllegalArgumentException("El pedido no pertenece a la sucursal seleccionada.");
        }
        pedidoService.cambiarEstado(idPedido, estado);
    }

    // ===== Inicio de cocina: estadisticas, actividad y alertas =====
    @Getter
    @AllArgsConstructor
    public static class Actividad {
        private final Integer pedidoId;
        private final String hora;
        private final String estado;
        private final String tipo;
    }

    @Getter
    @AllArgsConstructor
    public static class Alerta {
        private final String producto;
        private final int existencias;
        private final int minimo;
    }

    @Getter
    @AllArgsConstructor
    public static class Resumen {
        private final int activos;
        private final int pendientes;
        private final int preparacion;
        private final int listos;
        private final int demorados;
        private final int registradosHoy;
        private final int entregadosDeHoy;
        private final int empleadosActivos;
        private final int alertasStock;
        private final Integer proximoPedidoId;
        private final List<Actividad> actividades;
        private final List<Alerta> alertas;
    }

    @Transactional(readOnly = true)
    public Resumen obtenerResumen(Integer sucursalId) {
        Tablero tablero = obtenerTablero(sucursalId);
        if (sucursalId == null) {
            return new Resumen(0, 0, 0, 0, 0, 0, 0, 0, 0, null,
                    Collections.emptyList(), Collections.emptyList());
        }

        LocalDate hoy = LocalDate.now(ZONA);
        // Los estados ENTREGADO/PAGADO no guardan la hora de entrega.
        // Por eso solo contamos los pedidos REGISTRADOS hoy que están entregados.
        List<Pedido> hoyPedidos = pedidoRepository
                .findBySucursal_IdAndFechaHoraBetweenOrderByFechaHoraDesc(
                        sucursalId, hoy.atStartOfDay(), hoy.plusDays(1).atStartOfDay());
        int entregadosDeHoy = 0;
        List<Actividad> actividades = new ArrayList<>();
        for (Pedido pedido : hoyPedidos) {
            if ("ENTREGADO".equals(pedido.getEstado()) || "PAGADO".equals(pedido.getEstado())) {
                entregadosDeHoy++;
            }
            if (actividades.size() < 4) {
                LocalDateTime fecha = pedido.getFechaHora();
                actividades.add(new Actividad(pedido.getId(),
                        fecha == null ? "--:--" : fecha.format(HORA),
                        nombreEstado(pedido.getEstado()), nombreTipo(pedido.getTipo())));
            }
        }

        List<Alerta> alertas = new ArrayList<>();
        int totalAlertas = 0;
        for (Inventario i : inventarioRepository.findInventarioBajoMinimoPorSucursal(sucursalId)) {
            // Evitar mostrar el mismo producto dos veces si existen datos heredados.
            if (i.getProducto() == null || !i.getProducto().isActivo()) continue;
            totalAlertas++;
            if (alertas.size() < 3) {
                alertas.add(new Alerta(i.getProducto().getNombre(),
                        i.getExistencias(), i.getStockMinimo()));
            }
        }

        Integer proximo = tablero.getPendientes().isEmpty()
                ? null : tablero.getPendientes().get(0).getId();
        return new Resumen(tablero.getActivos(), tablero.getPendientes().size(),
                tablero.getPreparacion().size(), tablero.getListos().size(),
                tablero.getDemorados(), hoyPedidos.size(), entregadosDeHoy,
                empleadoRepository.findBySucursal_IdAndActivoTrue(sucursalId).size(),
                totalAlertas, proximo, actividades, alertas);
    }

    private void validarSucursalEmpresa(Integer sucursalId) {
        if (sucursalId == null) {
            throw new IllegalArgumentException("Debe seleccionar una sucursal.");
        }
        empresaContext.validarSucursalCocina(sucursalId);
        sucursalRepository.findByIdAndEmpresa_Id(
                sucursalId, empresaContext.getEmpresaIdActual())
                .orElseThrow(() -> new IllegalArgumentException(
                        "La sucursal no pertenece a la empresa activa."));
    }

    private String nombreEstado(String estado) {
        if (estado == null) return "Sin estado";
        return switch (estado) {
            case "PENDIENTE" -> "Nuevo";
            case "EN_PREPARACION" -> "En preparación";
            case "LISTO" -> "Listo para entregar";
            case "ENTREGADO" -> "Entregado";
            case "PAGADO" -> "Pagado";
            case "CANCELADO" -> "Cancelado";
            default -> estado;
        };
    }

    private String nombreTipo(String tipo) {
        if (tipo == null) return "Pedido";
        return switch (tipo) {
            case "SALON" -> "En el local";
            case "LLEVAR" -> "Para llevar";
            case "DOMICILIO" -> "Domicilio";
            default -> "Pedido";
        };
    }
}
