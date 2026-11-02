package com.restauorder.service;

import com.restauorder.domain.Mantenimiento.MantenimientoActualizacion;
import com.restauorder.domain.Mantenimiento.MantenimientoIncidencia;
import com.restauorder.domain.Mantenimiento.MantenimientoTarea;
import com.restauorder.repository.MantenimientoRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import java.math.BigDecimal;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Indicadores reales de la operación empresarial y seguimiento de mantenimiento. */
@Service
@RequiredArgsConstructor
public class MantenimientoService {

    private static final ZoneId ZONA = ZoneId.of("America/Costa_Rica");
    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM HH:mm");
    private final MantenimientoRepository mantenimientoRepository;
    private final JdbcTemplate jdbcTemplate;

    /** Datos observados en las tablas operativas. No incluyen métricas del sitio web. */
    @Getter
    @AllArgsConstructor
    public static class DiaPedidos {
        private final String etiqueta;
        private final long cantidad;
        private final int altura;
    }

    @Getter
    @AllArgsConstructor
    public static class PedidoReciente {
        private final int id;
        private final String sucursal;
        private final String tipo;
        private final String estado;
        private final LocalDateTime fecha;
        private final BigDecimal total;
        public String getFechaTexto() { return fecha == null ? "" : fecha.format(FORMATO); }
    }

    @Getter
    @AllArgsConstructor
    public static class AlertaStock {
        private final String producto;
        private final String sucursal;
        private final int existencias;
        private final int minimo;
    }

    @Getter
    @AllArgsConstructor
    public static class ProductoVendido {
        private final String nombre;
        private final long unidades;
    }

    @Getter
    @AllArgsConstructor
    public static class ResumenEmpresa {
        private final long pedidosHoy;
        private final long pedidosAyer;
        private final long pedidosActivos;
        private final long pedidosPendientes;
        private final long pedidosPreparacion;
        private final long pedidosListos;
        private final long pedidosEntregadosHoy;
        private final long pedidosCanceladosMes;
        private final long pedidosMes;
        private final long pedidosSalonMes;
        private final long pedidosLlevarMes;
        private final long pedidosDomicilioMes;
        private final BigDecimal cobrosHoy;
        private final BigDecimal cobrosMes;
        private final BigDecimal comprasMes;
        private final BigDecimal ticketPromedioMes;
        private final long pagosMes;
        private final long stockBajo;
        private final long clientes;
        private final long empleadosActivos;
        private final long sucursalesActivas;
        private final long incidenciasAbiertas;
        private final long tareasPendientes;
        private final long actualizacionesPendientes;
        private final List<DiaPedidos> pedidosUltimaSemana;
        private final List<PedidoReciente> pedidosRecientes;
        private final List<AlertaStock> alertasStock;
        private final List<ProductoVendido> productosVendidos;
        private final List<MantenimientoTarea> tareasRecientes;
        private final String fechaConsulta;
    }

    private long contar(String sql, Object... args) {
        Long resultado = jdbcTemplate.queryForObject(sql, Long.class, args);
        return resultado == null ? 0 : resultado;
    }

    private BigDecimal monto(String sql, Object... args) {
        BigDecimal resultado = jdbcTemplate.queryForObject(sql, BigDecimal.class, args);
        return resultado == null ? BigDecimal.ZERO : resultado;
    }

    @Transactional(readOnly = true)
    public ResumenEmpresa obtenerIndicadoresEmpresa() {
        LocalDate hoy = LocalDate.now(ZONA);
        LocalDateTime inicioHoy = hoy.atStartOfDay();
        LocalDateTime inicioManana = hoy.plusDays(1).atStartOfDay();
        LocalDateTime inicioAyer = hoy.minusDays(1).atStartOfDay();
        LocalDateTime inicioMes = hoy.withDayOfMonth(1).atStartOfDay();
        LocalDateTime inicioMesSiguiente = hoy.plusMonths(1).withDayOfMonth(1).atStartOfDay();
        LocalDateTime inicioSemana = hoy.minusDays(6).atStartOfDay();

        long pedidosHoy = contar("SELECT COUNT(*) FROM pedido WHERE fecha_hora >= ? AND fecha_hora < ?", inicioHoy, inicioManana);
        long pedidosAyer = contar("SELECT COUNT(*) FROM pedido WHERE fecha_hora >= ? AND fecha_hora < ?", inicioAyer, inicioHoy);
        long pendientes = contar("SELECT COUNT(*) FROM pedido WHERE estado = 'PENDIENTE'");
        long preparando = contar("SELECT COUNT(*) FROM pedido WHERE estado = 'EN_PREPARACION'");
        long listos = contar("SELECT COUNT(*) FROM pedido WHERE estado = 'LISTO'");
        long entregadosHoy = contar("SELECT COUNT(*) FROM pedido WHERE estado = 'ENTREGADO' AND fecha_hora >= ? AND fecha_hora < ?", inicioHoy, inicioManana);
        long canceladosMes = contar("SELECT COUNT(*) FROM pedido WHERE estado = 'CANCELADO' AND fecha_hora >= ? AND fecha_hora < ?", inicioMes, inicioMesSiguiente);
        long pedidosMes = contar("SELECT COUNT(*) FROM pedido WHERE fecha_hora >= ? AND fecha_hora < ?", inicioMes, inicioMesSiguiente);
        long salon = contar("SELECT COUNT(*) FROM pedido WHERE tipo = 'SALON' AND fecha_hora >= ? AND fecha_hora < ?", inicioMes, inicioMesSiguiente);
        long llevar = contar("SELECT COUNT(*) FROM pedido WHERE tipo = 'LLEVAR' AND fecha_hora >= ? AND fecha_hora < ?", inicioMes, inicioMesSiguiente);
        long domicilio = contar("SELECT COUNT(*) FROM pedido WHERE tipo = 'DOMICILIO' AND fecha_hora >= ? AND fecha_hora < ?", inicioMes, inicioMesSiguiente);

        // Cobros: suma de pagos registrados; no equivalen a ganancias netas.
        BigDecimal cobrosHoy = monto("SELECT COALESCE(SUM(monto), 0) FROM pago WHERE fecha_hora >= ? AND fecha_hora < ?", inicioHoy, inicioManana);
        BigDecimal cobrosMes = monto("SELECT COALESCE(SUM(monto), 0) FROM pago WHERE fecha_hora >= ? AND fecha_hora < ?", inicioMes, inicioMesSiguiente);
        long pagosMes = contar("SELECT COUNT(*) FROM pago WHERE fecha_hora >= ? AND fecha_hora < ?", inicioMes, inicioMesSiguiente);
        BigDecimal ticketPromedio = monto("SELECT COALESCE(AVG(total), 0) FROM pedido WHERE estado = 'PAGADO' AND fecha_hora >= ? AND fecha_hora < ?", inicioMes, inicioMesSiguiente);
        BigDecimal comprasMes = monto("SELECT COALESCE(SUM(total), 0) FROM compra WHERE estado <> 'ANULADA' AND fecha_hora >= ? AND fecha_hora < ?", inicioMes, inicioMesSiguiente);
        long stockBajo = contar("SELECT COUNT(*) FROM inventario WHERE existencias <= stock_minimo");
        long clientes = contar("SELECT COUNT(*) FROM cliente");
        long empleados = contar("SELECT COUNT(*) FROM empleado WHERE activo = TRUE");
        long sucursales = contar("SELECT COUNT(*) FROM sucursal WHERE activa = TRUE");

        Map<LocalDate, Long> porDia = new HashMap<>();
        jdbcTemplate.query("SELECT DATE(fecha_hora) AS dia, COUNT(*) AS cantidad FROM pedido "
                + "WHERE fecha_hora >= ? AND fecha_hora < ? GROUP BY DATE(fecha_hora)",
                rs -> { porDia.put(rs.getDate("dia").toLocalDate(), rs.getLong("cantidad")); },
                inicioSemana, inicioManana);
        long maximo = Math.max(1, porDia.values().stream().mapToLong(Long::longValue).max().orElse(0));
        List<DiaPedidos> semana = new ArrayList<>();
        DateTimeFormatter diaFormato = DateTimeFormatter.ofPattern("EEE", new java.util.Locale("es", "CR"));
        for (int n = 6; n >= 0; n--) {
            LocalDate dia = hoy.minusDays(n);
            long cantidad = porDia.getOrDefault(dia, 0L);
            int altura = cantidad == 0 ? 3 : (int) Math.max(7, Math.round(cantidad * 100.0 / maximo));
            semana.add(new DiaPedidos(dia.format(diaFormato), cantidad, altura));
        }
        List<PedidoReciente> recientes = jdbcTemplate.query(
                "SELECT p.id, s.nombre AS sucursal, p.tipo, p.estado, p.fecha_hora, p.total "
                + "FROM pedido p JOIN sucursal s ON s.id = p.sucursal_id "
                + "ORDER BY p.fecha_hora DESC, p.id DESC LIMIT 6",
                (rs, row) -> new PedidoReciente(rs.getInt("id"), rs.getString("sucursal"),
                        rs.getString("tipo"), rs.getString("estado"),
                        rs.getTimestamp("fecha_hora").toLocalDateTime(), rs.getBigDecimal("total")));
        List<AlertaStock> alertas = jdbcTemplate.query(
                "SELECT p.nombre AS producto, s.nombre AS sucursal, i.existencias, i.stock_minimo "
                + "FROM inventario i JOIN producto p ON p.id = i.producto_id "
                + "JOIN sucursal s ON s.id = i.sucursal_id "
                + "WHERE i.existencias <= i.stock_minimo "
                + "ORDER BY i.existencias ASC, p.nombre ASC LIMIT 5",
                (rs, row) -> new AlertaStock(rs.getString("producto"), rs.getString("sucursal"),
                        rs.getInt("existencias"), rs.getInt("stock_minimo")));
        List<ProductoVendido> productos = jdbcTemplate.query(
                "SELECT pr.nombre, SUM(d.cantidad) AS unidades "
                + "FROM detalle_pedido d JOIN producto pr ON pr.id = d.producto_id "
                + "JOIN pedido p ON p.id = d.pedido_id "
                + "WHERE p.estado <> 'CANCELADO' AND p.fecha_hora >= ? AND p.fecha_hora < ? "
                + "GROUP BY pr.id, pr.nombre ORDER BY unidades DESC LIMIT 5",
                (rs, row) -> new ProductoVendido(rs.getString("nombre"), rs.getLong("unidades")),
                inicioMes, inicioMesSiguiente);

        List<MantenimientoIncidencia> incidencias = mantenimientoRepository.listarIncidencias();
        List<MantenimientoTarea> tareas = mantenimientoRepository.listarTareas();
        List<MantenimientoActualizacion> actualizaciones = mantenimientoRepository.listarActualizaciones();
        return new ResumenEmpresa(pedidosHoy, pedidosAyer, pendientes + preparando + listos,
                pendientes, preparando, listos, entregadosHoy, canceladosMes, pedidosMes,
                salon, llevar, domicilio, cobrosHoy, cobrosMes, comprasMes,
                ticketPromedio, pagosMes, stockBajo, clientes, empleados, sucursales,
                incidencias.stream().filter(i -> !"RESUELTA".equals(i.getEstado())).count(),
                tareas.stream().filter(t -> !t.isCompletada()).count(),
                actualizaciones.stream().filter(a -> !"COMPLETADA".equals(a.getEstado())).count(),
                semana, recientes, alertas, productos, tareas.stream().limit(5).toList(),
                LocalDateTime.now(ZONA).format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
    }

    @Transactional(readOnly = true)
    public List<MantenimientoIncidencia> listarIncidencias() {
        return mantenimientoRepository.listarIncidencias();
    }

    @Transactional(readOnly = true)
    public List<MantenimientoTarea> listarTareas() {
        return mantenimientoRepository.listarTareas();
    }

    @Transactional(readOnly = true)
    public List<MantenimientoActualizacion> listarActualizaciones() {
        return mantenimientoRepository.listarActualizaciones();
    }

    private String validarTexto(String texto, String campo, int maximo) {
        if (texto == null || texto.trim().isEmpty())
            throw new IllegalArgumentException("El campo " + campo + " es obligatorio.");
        texto = texto.trim();
        if (texto.length() > maximo)
            throw new IllegalArgumentException("El campo " + campo + " supera " + maximo + " caracteres.");
        return texto;
    }

    private String opcional(String texto, int maximo) {
        if (texto == null || texto.isBlank()) return null;
        if (texto.trim().length() > maximo)
            throw new IllegalArgumentException("El texto supera " + maximo + " caracteres.");
        return texto.trim();
    }

    private String validarOpcion(String opcion, String... permitidos) {
        for (String valido : permitidos) if (valido.equals(opcion)) return opcion;
        throw new IllegalArgumentException("La opción seleccionada no es válida.");
    }

    @Transactional
    public void crearIncidencia(String titulo, String descripcion, String severidad) {
        MantenimientoIncidencia entidad = new MantenimientoIncidencia();
        entidad.setTitulo(validarTexto(titulo, "título", 140));
        entidad.setDescripcion(opcional(descripcion, 2000));
        entidad.setSeveridad(validarOpcion(severidad, "BAJA", "MEDIA", "ALTA"));
        mantenimientoRepository.guardarIncidencia(entidad);
    }

    @Transactional
    public void cambiarEstadoIncidencia(Integer id, String estado) {
        MantenimientoIncidencia entidad = mantenimientoRepository.buscarIncidencia(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe la incidencia."));
        entidad.setEstado(validarOpcion(estado, "ABIERTA", "INVESTIGANDO", "RESUELTA"));
        mantenimientoRepository.guardarIncidencia(entidad);
    }

    @Transactional
    public void crearTarea(String titulo, String descripcion, String prioridad, String responsable) {
        MantenimientoTarea entidad = new MantenimientoTarea();
        entidad.setTitulo(validarTexto(titulo, "título", 160));
        entidad.setDescripcion(opcional(descripcion, 2000));
        entidad.setResponsable(opcional(responsable, 100));
        entidad.setPrioridad(validarOpcion(prioridad, "BAJA", "MEDIA", "ALTA"));
        mantenimientoRepository.guardarTarea(entidad);
    }

    @Transactional
    public void completarTarea(Integer id, boolean completada) {
        MantenimientoTarea entidad = mantenimientoRepository.buscarTarea(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe la tarea."));
        entidad.setCompletada(completada);
        entidad.setFechaFinalizacion(completada ? LocalDateTime.now(ZONA) : null);
        mantenimientoRepository.guardarTarea(entidad);
    }

    @Transactional
    public void crearActualizacion(String titulo, String descripcion, String version,
            LocalDateTime programadaPara) {
        MantenimientoActualizacion entidad = new MantenimientoActualizacion();
        entidad.setTitulo(validarTexto(titulo, "título", 140));
        entidad.setDescripcion(opcional(descripcion, 2000));
        entidad.setVersion(opcional(version, 40));
        entidad.setProgramadaPara(programadaPara);
        mantenimientoRepository.guardarActualizacion(entidad);
    }

    @Transactional
    public void cambiarEstadoActualizacion(Integer id, String estado) {
        MantenimientoActualizacion entidad = mantenimientoRepository.buscarActualizacion(id)
                .orElseThrow(() -> new IllegalArgumentException("No existe la actualización."));
        entidad.setEstado(validarOpcion(estado, "PLANIFICADA", "EN_PROGRESO", "COMPLETADA"));
        mantenimientoRepository.guardarActualizacion(entidad);
    }
}
