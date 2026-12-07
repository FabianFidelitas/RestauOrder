package com.restauorder.service;

import com.restauorder.domain.MantenimientoActualizacion;
import com.restauorder.domain.MantenimientoIncidencia;
import com.restauorder.domain.MantenimientoTarea;
import com.restauorder.repository.MantenimientoRepository;
import com.restauorder.repository.EmpresaRepository;
import com.restauorder.domain.Empleado;
import com.restauorder.domain.Empresa;
import com.restauorder.domain.Sucursal;
import com.restauorder.repository.UsuarioRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Map;
import java.util.HashMap;
import java.math.BigDecimal;
import java.util.List;
import java.util.Arrays;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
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
    private final EmpresaRepository empresaRepository;
    private final EmpresaService empresaContext;
    private final UsuarioRepository usuarioRepository;
    private final EmpleadoService empleadoService;

    public Sucursal sucursalDeTrabajo() {
        if (empresaContext.esGerente()) {
            return empresaContext.getSucursalGerenteActualOptional().orElseThrow();
        }
        var asignada = empresaContext.getSucursalAsignadaAlUsuarioOptional();
        if (empresaContext.esAdministrador()) return asignada.orElse(null);
        return asignada.orElseThrow(() -> new AccessDeniedException("No tiene una sucursal activa asignada."));
    }

    private Integer sucursalIdOperativa() {
        if (empresaContext.esAdministrador()) return null;
        return sucursalDeTrabajo().getId();
    }

    private Integer usuarioActualId() {
        String correo = SecurityContextHolder.getContext().getAuthentication().getName();
        return usuarioRepository.findByCorreo(correo).orElseThrow().getId();
    }

    public record ResumenPersonal(List<MantenimientoActualizacion> pendientes, long completadasMes) {}

    @Transactional(readOnly = true)
    public ResumenPersonal obtenerResumenPersonal() {
        var registros = listarActualizaciones();
        var pendientes = registros.stream().filter(a -> !"COMPLETADA".equals(a.getEstado())).toList();
        var inicio = LocalDate.now(ZONA).withDayOfMonth(1).atStartOfDay();
        var fin = inicio.plusMonths(1);
        Integer usuarioId = usuarioActualId();
        long completadas = registros.stream().filter(a -> "COMPLETADA".equals(a.getEstado())
                && usuarioId.equals(a.getCompletadaPorId()) && a.getFechaFinalizacion() != null
                && !a.getFechaFinalizacion().isBefore(inicio) && a.getFechaFinalizacion().isBefore(fin)).count();
        return new ResumenPersonal(pendientes, completadas);
    }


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

    /** Añade el filtro de sucursal a consultas que ya unen sucursal con alias s. */
    private String filtrarSucursal(String sql, Integer sucursalId) {
        if (sucursalId == null) return sql;
        int indice = sql.length();
        for (String corte : List.of(" GROUP BY ", " ORDER BY ", " LIMIT ")) {
            int encontrado = sql.indexOf(corte);
            if (encontrado >= 0 && encontrado < indice) indice = encontrado;
        }
        return sql.substring(0, indice) + " AND s.id = ? " + sql.substring(indice);
    }

    private Object[] argumentosSucursal(Integer sucursalId, Object... argumentos) {
        if (sucursalId == null) return argumentos;
        Object[] resultado = Arrays.copyOf(argumentos, argumentos.length + 1);
        resultado[argumentos.length] = sucursalId;
        return resultado;
    }

    private long contarConSucursal(String sql, Integer sucursalId, Object... argumentos) {
        return contar(filtrarSucursal(sql, sucursalId), argumentosSucursal(sucursalId, argumentos));
    }

    private BigDecimal montoConSucursal(String sql, Integer sucursalId, Object... argumentos) {
        return monto(filtrarSucursal(sql, sucursalId), argumentosSucursal(sucursalId, argumentos));
    }

    private List<MantenimientoIncidencia> incidenciasEmpresa(Integer empresaId, Integer sucursalId) {
        return sucursalId == null ? mantenimientoRepository.listarIncidencias(empresaId)
                : mantenimientoRepository.listarIncidenciasPorSucursal(empresaId, sucursalId);
    }

    private List<MantenimientoTarea> tareasEmpresa(Integer empresaId, Integer sucursalId) {
        return sucursalId == null ? mantenimientoRepository.listarTareas(empresaId)
                : mantenimientoRepository.listarTareasPorSucursal(empresaId, sucursalId);
    }

    private List<MantenimientoActualizacion> actualizacionesEmpresa(Integer empresaId, Integer sucursalId) {
        return sucursalId == null ? mantenimientoRepository.listarActualizaciones(empresaId)
                : mantenimientoRepository.listarActualizacionesPorSucursal(empresaId, sucursalId);
    }

    @Transactional(readOnly = true)
    public ResumenEmpresa obtenerIndicadoresEmpresa() {
        Integer empresaId = empresaContext.getEmpresaIdActual();
        Integer sucursalId = empresaContext.esGerente() ? empresaContext.getSucursalGerenteActualId() : null;
        LocalDate hoy = LocalDate.now(ZONA);
        LocalDateTime inicioHoy = hoy.atStartOfDay();
        LocalDateTime inicioManana = hoy.plusDays(1).atStartOfDay();
        LocalDateTime inicioAyer = hoy.minusDays(1).atStartOfDay();
        LocalDateTime inicioMes = hoy.withDayOfMonth(1).atStartOfDay();
        LocalDateTime inicioMesSiguiente = hoy.plusMonths(1).withDayOfMonth(1).atStartOfDay();
        LocalDateTime inicioSemana = hoy.minusDays(6).atStartOfDay();

        long pedidosHoy = contarConSucursal("SELECT COUNT(*) FROM pedido p JOIN sucursal s ON s.id=p.sucursal_id WHERE s.empresa_id=? AND p.fecha_hora >= ? AND p.fecha_hora < ?", sucursalId, empresaId, inicioHoy, inicioManana);
        long pedidosAyer = contarConSucursal("SELECT COUNT(*) FROM pedido p JOIN sucursal s ON s.id=p.sucursal_id WHERE s.empresa_id=? AND p.fecha_hora >= ? AND p.fecha_hora < ?", sucursalId, empresaId, inicioAyer, inicioHoy);
        long pendientes = contarConSucursal("SELECT COUNT(*) FROM pedido p JOIN sucursal s ON s.id=p.sucursal_id WHERE s.empresa_id=? AND p.estado = 'PENDIENTE'", sucursalId, empresaId);
        long preparando = contarConSucursal("SELECT COUNT(*) FROM pedido p JOIN sucursal s ON s.id=p.sucursal_id WHERE s.empresa_id=? AND p.estado = 'EN_PREPARACION'", sucursalId, empresaId);
        long listos = contarConSucursal("SELECT COUNT(*) FROM pedido p JOIN sucursal s ON s.id=p.sucursal_id WHERE s.empresa_id=? AND p.estado = 'LISTO'", sucursalId, empresaId);
        long entregadosHoy = contarConSucursal("SELECT COUNT(*) FROM pedido p JOIN sucursal s ON s.id=p.sucursal_id WHERE s.empresa_id=? AND p.estado = 'ENTREGADO' AND p.fecha_hora >= ? AND p.fecha_hora < ?", sucursalId, empresaId, inicioHoy, inicioManana);
        long canceladosMes = contarConSucursal("SELECT COUNT(*) FROM pedido p JOIN sucursal s ON s.id=p.sucursal_id WHERE s.empresa_id=? AND p.estado = 'CANCELADO' AND p.fecha_hora >= ? AND p.fecha_hora < ?", sucursalId, empresaId, inicioMes, inicioMesSiguiente);
        long pedidosMes = contarConSucursal("SELECT COUNT(*) FROM pedido p JOIN sucursal s ON s.id=p.sucursal_id WHERE s.empresa_id=? AND p.fecha_hora >= ? AND p.fecha_hora < ?", sucursalId, empresaId, inicioMes, inicioMesSiguiente);
        long salon = contarConSucursal("SELECT COUNT(*) FROM pedido p JOIN sucursal s ON s.id=p.sucursal_id WHERE s.empresa_id=? AND p.tipo = 'SALON' AND p.fecha_hora >= ? AND p.fecha_hora < ?", sucursalId, empresaId, inicioMes, inicioMesSiguiente);
        long llevar = contarConSucursal("SELECT COUNT(*) FROM pedido p JOIN sucursal s ON s.id=p.sucursal_id WHERE s.empresa_id=? AND p.tipo = 'LLEVAR' AND p.fecha_hora >= ? AND p.fecha_hora < ?", sucursalId, empresaId, inicioMes, inicioMesSiguiente);
        long domicilio = contarConSucursal("SELECT COUNT(*) FROM pedido p JOIN sucursal s ON s.id=p.sucursal_id WHERE s.empresa_id=? AND p.tipo = 'DOMICILIO' AND p.fecha_hora >= ? AND p.fecha_hora < ?", sucursalId, empresaId, inicioMes, inicioMesSiguiente);

        BigDecimal cobrosHoy = montoConSucursal("SELECT COALESCE(SUM(pg.monto), 0) FROM pago pg JOIN pedido p ON p.id=pg.pedido_id JOIN sucursal s ON s.id=p.sucursal_id WHERE s.empresa_id=? AND pg.fecha_hora >= ? AND pg.fecha_hora < ?", sucursalId, empresaId, inicioHoy, inicioManana);
        BigDecimal cobrosMes = montoConSucursal("SELECT COALESCE(SUM(pg.monto), 0) FROM pago pg JOIN pedido p ON p.id=pg.pedido_id JOIN sucursal s ON s.id=p.sucursal_id WHERE s.empresa_id=? AND pg.fecha_hora >= ? AND pg.fecha_hora < ?", sucursalId, empresaId, inicioMes, inicioMesSiguiente);
        long pagosMes = contarConSucursal("SELECT COUNT(*) FROM pago pg JOIN pedido p ON p.id=pg.pedido_id JOIN sucursal s ON s.id=p.sucursal_id WHERE s.empresa_id=? AND pg.fecha_hora >= ? AND pg.fecha_hora < ?", sucursalId, empresaId, inicioMes, inicioMesSiguiente);
        BigDecimal ticketPromedio = montoConSucursal("SELECT COALESCE(AVG(p.total), 0) FROM pedido p JOIN sucursal s ON s.id=p.sucursal_id WHERE s.empresa_id=? AND p.estado = 'PAGADO' AND p.fecha_hora >= ? AND p.fecha_hora < ?", sucursalId, empresaId, inicioMes, inicioMesSiguiente);
        BigDecimal comprasMes = montoConSucursal("SELECT COALESCE(SUM(c.total), 0) FROM compra c JOIN sucursal s ON s.id=c.sucursal_id WHERE s.empresa_id=? AND c.estado <> 'ANULADA' AND c.fecha_hora >= ? AND c.fecha_hora < ?", sucursalId, empresaId, inicioMes, inicioMesSiguiente);
        long stockBajo = contarConSucursal("SELECT COUNT(*) FROM inventario i JOIN sucursal s ON s.id=i.sucursal_id WHERE s.empresa_id=? AND i.existencias <= i.stock_minimo", sucursalId, empresaId);
        long clientes = sucursalId == null
                ? contar("SELECT COUNT(*) FROM cliente WHERE empresa_id=?", empresaId)
                : contar("SELECT COUNT(DISTINCT p.cliente_id) FROM pedido p JOIN sucursal s ON s.id=p.sucursal_id WHERE s.empresa_id=? AND s.id=? AND p.cliente_id IS NOT NULL", empresaId, sucursalId);
        long empleados = contarConSucursal("SELECT COUNT(*) FROM empleado e JOIN sucursal s ON s.id=e.sucursal_id WHERE s.empresa_id=? AND e.activo = TRUE", sucursalId, empresaId);
        long sucursales = sucursalId == null
                ? contar("SELECT COUNT(*) FROM sucursal WHERE empresa_id=? AND activa = TRUE", empresaId) : 1L;

        Map<LocalDate, Long> porDia = new HashMap<>();
        String sqlSemana = filtrarSucursal("SELECT DATE(p.fecha_hora) AS dia, COUNT(*) AS cantidad FROM pedido p "
                + "JOIN sucursal s ON s.id=p.sucursal_id WHERE s.empresa_id=? AND p.fecha_hora >= ? AND p.fecha_hora < ? GROUP BY DATE(p.fecha_hora)", sucursalId);
        jdbcTemplate.query(sqlSemana,
                rs -> { porDia.put(rs.getDate("dia").toLocalDate(), rs.getLong("cantidad")); },
                argumentosSucursal(sucursalId, empresaId, inicioSemana, inicioManana));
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
                filtrarSucursal("SELECT p.id, s.nombre AS sucursal, p.tipo, p.estado, p.fecha_hora, p.total "
                + "FROM pedido p JOIN sucursal s ON s.id = p.sucursal_id WHERE s.empresa_id = ? "
                + "ORDER BY p.fecha_hora DESC, p.id DESC LIMIT 6", sucursalId),
                (rs, row) -> new PedidoReciente(rs.getInt("id"), rs.getString("sucursal"),
                        rs.getString("tipo"), rs.getString("estado"),
                        rs.getTimestamp("fecha_hora").toLocalDateTime(), rs.getBigDecimal("total")),
                argumentosSucursal(sucursalId, empresaId));
        List<AlertaStock> alertas = jdbcTemplate.query(
                filtrarSucursal("SELECT p.nombre AS producto, s.nombre AS sucursal, i.existencias, i.stock_minimo "
                + "FROM inventario i JOIN producto p ON p.id = i.producto_id "
                + "JOIN sucursal s ON s.id = i.sucursal_id "
                + "WHERE s.empresa_id = ? AND i.existencias <= i.stock_minimo "
                + "ORDER BY i.existencias ASC, p.nombre ASC LIMIT 5", sucursalId),
                (rs, row) -> new AlertaStock(rs.getString("producto"), rs.getString("sucursal"),
                        rs.getInt("existencias"), rs.getInt("stock_minimo")),
                argumentosSucursal(sucursalId, empresaId));
        List<ProductoVendido> productos = jdbcTemplate.query(
                filtrarSucursal("SELECT pr.nombre, SUM(d.cantidad) AS unidades "
                + "FROM detalle_pedido d JOIN producto pr ON pr.id = d.producto_id "
                + "JOIN pedido p ON p.id = d.pedido_id "
                + "JOIN sucursal s ON s.id=p.sucursal_id "
                + "WHERE s.empresa_id = ? AND p.estado <> 'CANCELADO' AND p.fecha_hora >= ? AND p.fecha_hora < ? "
                + "GROUP BY pr.id, pr.nombre ORDER BY unidades DESC LIMIT 5", sucursalId),
                (rs, row) -> new ProductoVendido(rs.getString("nombre"), rs.getLong("unidades")),
                argumentosSucursal(sucursalId, empresaId, inicioMes, inicioMesSiguiente));

        List<MantenimientoIncidencia> incidencias = incidenciasEmpresa(empresaId, sucursalId);
        List<MantenimientoTarea> tareas = tareasEmpresa(empresaId, sucursalId);
        List<MantenimientoActualizacion> actualizaciones = actualizacionesEmpresa(empresaId, sucursalId);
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
        Integer empresaId = empresaContext.getEmpresaIdActual();
        Integer sucursalId = sucursalIdOperativa();
        return incidenciasEmpresa(empresaId, sucursalId);
    }

    @Transactional(readOnly = true)
    public List<MantenimientoTarea> listarTareas() {
        Integer empresaId = empresaContext.getEmpresaIdActual();
        Integer sucursalId = sucursalIdOperativa();
        var tareas = tareasEmpresa(empresaId, sucursalId);
        if (empresaContext.esAdministrador() || empresaContext.esGerente()) return tareas;
        Integer empleado = empleadoActualId();
        return tareas.stream().filter(t -> t.getEmpleadoResponsable() == null
                || t.getEmpleadoResponsable().getId().equals(empleado)).toList();
    }

    @Transactional(readOnly = true)
    public List<MantenimientoActualizacion> listarActualizaciones() {
        Integer empresaId = empresaContext.getEmpresaIdActual();
        Integer sucursalId = sucursalIdOperativa();
        return actualizacionesEmpresa(empresaId, sucursalId);
    }

    private MantenimientoIncidencia buscarIncidenciaAutorizada(Integer id, Integer empresaId) {
        Integer sucursalId = sucursalIdOperativa();
        if (sucursalId != null) {
            return mantenimientoRepository.buscarIncidenciaPorSucursal(
                    id, empresaId, sucursalId)
                    .orElseThrow(() -> new IllegalArgumentException("No existe la incidencia en la sucursal activa."));
        }
        return mantenimientoRepository.buscarIncidencia(id, empresaId)
                .orElseThrow(() -> new IllegalArgumentException("No existe la incidencia."));
    }

    private MantenimientoTarea buscarTareaAutorizada(Integer id, Integer empresaId) {
        Integer sucursalId = sucursalIdOperativa();
        if (sucursalId != null) {
            return mantenimientoRepository.buscarTareaPorSucursal(
                    id, empresaId, sucursalId)
                    .orElseThrow(() -> new IllegalArgumentException("No existe la tarea en la sucursal activa."));
        }
        return mantenimientoRepository.buscarTarea(id, empresaId)
                .orElseThrow(() -> new IllegalArgumentException("No existe la tarea."));
    }

    private MantenimientoActualizacion buscarActualizacionAutorizada(Integer id, Integer empresaId) {
        Integer sucursalId = sucursalIdOperativa();
        if (sucursalId != null) {
            return mantenimientoRepository.buscarActualizacionPorSucursal(
                    id, empresaId, sucursalId)
                    .orElseThrow(() -> new IllegalArgumentException("No existe la actualización en la sucursal activa."));
        }
        return mantenimientoRepository.buscarActualizacion(id, empresaId)
                .orElseThrow(() -> new IllegalArgumentException("No existe la actualización."));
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
        entidad.setEmpresa(empresaRepository.getReferenceById(empresaContext.getEmpresaIdActual()));
        entidad.setSucursal(sucursalDeTrabajo());
        entidad.setTitulo(validarTexto(titulo, "título", 140));
        entidad.setDescripcion(opcional(descripcion, 2000));
        entidad.setSeveridad(validarOpcion(severidad, "BAJA", "MEDIA", "ALTA"));
        mantenimientoRepository.guardarIncidencia(entidad);
    }

    @Transactional
    public void cambiarEstadoIncidencia(Integer id, String estado) {
        MantenimientoIncidencia entidad = buscarIncidenciaAutorizada(id, empresaContext.getEmpresaIdActual());
        entidad.setEstado(validarOpcion(estado, "ABIERTA", "INVESTIGANDO", "RESUELTA"));
        mantenimientoRepository.guardarIncidencia(entidad);
    }

    @Transactional(readOnly = true)
    public List<Empleado> responsablesDisponibles() {
        Integer sucursalId = sucursalIdOperativa();
        var empleados = sucursalId == null ? empleadoService.getEmpleadosPorRol("MANTENIMIENTO")
                : empleadoService.getEmpleadosPorSucursalYRol(sucursalId, "MANTENIMIENTO");
        return empleados.stream().filter(Empleado::isActivo).toList();
    }

    @Transactional
    public void crearTarea(String titulo, String descripcion, String prioridad, Integer responsableId, String frecuencia) {
        Empleado responsable = responsablesDisponibles().stream().filter(e -> e.getId().equals(responsableId))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Seleccione un empleado de mantenimiento disponible."));
        MantenimientoTarea entidad = new MantenimientoTarea();
        entidad.setEmpresa(responsable.getSucursal().getEmpresa());
        entidad.setSucursal(responsable.getSucursal());
        entidad.setEmpleadoResponsable(responsable);
        entidad.setFrecuencia(validarOpcion(frecuencia, "UNICA", "SEMANAL", "MENSUAL"));
        entidad.setTitulo(validarTexto(titulo, "título", 160));
        entidad.setDescripcion(opcional(descripcion, 2000));
        entidad.setPrioridad(validarOpcion(prioridad, "BAJA", "MEDIA", "ALTA"));
        mantenimientoRepository.guardarTarea(entidad);
    }

    private Integer empleadoActualId() {
        var empleado = usuarioRepository.findOneByCorreo(SecurityContextHolder.getContext()
                .getAuthentication().getName()).orElseThrow().getEmpleado();
        return empleado == null ? null : empleado.getId();
    }

    @Transactional
    public void completarTarea(Integer id, boolean completada, LocalDate periodo) {
        MantenimientoTarea entidad = buscarTareaAutorizada(id, empresaContext.getEmpresaIdActual());
        if (!empresaContext.esAdministrador() && !empresaContext.esGerente() && entidad.getEmpleadoResponsable() != null
                && !entidad.getEmpleadoResponsable().getId().equals(empleadoActualId())) {
            throw new IllegalArgumentException("Esta tarea está asignada a otro empleado.");
        }
        var ahora = LocalDateTime.now(ZONA);
        if (!entidad.periodo(ahora.toLocalDate()).equals(periodo)) {
            throw new IllegalArgumentException("El período cambió. Revise la tarea antes de confirmarla.");
        }
        if (entidad.isCompletada() == completada) return;
        if (completada) {
            jdbcTemplate.update("INSERT INTO mantenimiento_tarea_cierre(tarea_id,periodo,fecha,usuario_id) VALUES(?,?,?,?)",
                    id, periodo, ahora, usuarioActualId());
        } else {
            jdbcTemplate.update("DELETE FROM mantenimiento_tarea_cierre WHERE tarea_id=? AND periodo=?", id, periodo);
        }
        entidad.setCompletada(completada);
        entidad.setFechaFinalizacion(completada ? ahora : null);
    }

    public record CierreTarea(String titulo, LocalDateTime fecha, String autor) {}
    public record AvanceTareas(List<MantenimientoTarea> pendientes, List<CierreTarea> cierres, int porcentaje) {}

    @Transactional(readOnly = true)
    public AvanceTareas avanceTareas(boolean historico) {
        Integer empleado = empleadoActualId();
        boolean personal = !empresaContext.esAdministrador() && !empresaContext.esGerente();
        var pendientes = listarTareas().stream().filter(t -> !t.isCompletada()).toList();
        var inicio = LocalDate.now(ZONA).withDayOfMonth(1).atStartOfDay();
        String sql = "SELECT t.titulo,c.fecha,u.correo FROM mantenimiento_tarea_cierre c JOIN mantenimiento_tarea t ON t.id=c.tarea_id LEFT JOIN usuario u ON u.id=c.usuario_id "
                + "WHERE t.empresa_id=?";
        List<Object> args = new ArrayList<>(List.of(empresaContext.getEmpresaIdActual()));
        if (!historico) {
            sql += " AND c.fecha>=? AND c.fecha<?";
            args.add(inicio);
            args.add(inicio.plusMonths(1));
        }
        Integer sucursal = sucursalIdOperativa();
        if (sucursal != null) {
            sql += " AND t.sucursal_id=?";
            args.add(sucursal);
        }
        if (personal) {
            sql += " AND (t.responsable_id=? OR (t.responsable_id IS NULL AND c.usuario_id=?))";
            args.add(empleado);
            args.add(usuarioActualId());
        }
        var cierres = jdbcTemplate.query(sql + " ORDER BY c.fecha DESC", (rs, fila) ->
                new CierreTarea(rs.getString(1), rs.getTimestamp(2).toLocalDateTime(), rs.getString(3)), args.toArray());
        int total = pendientes.size() + cierres.size();
        return new AvanceTareas(pendientes, cierres, total == 0 ? 0 : Math.round(100f * cierres.size() / total));
    }

    @Transactional
    public void crearActualizacion(String titulo, String descripcion, String version,
            LocalDateTime programadaPara) {
        MantenimientoActualizacion entidad = new MantenimientoActualizacion();
        entidad.setEmpresa(empresaRepository.getReferenceById(empresaContext.getEmpresaIdActual()));
        entidad.setSucursal(sucursalDeTrabajo());
        entidad.setTitulo(validarTexto(titulo, "título", 140));
        entidad.setDescripcion(opcional(descripcion, 2000));
        entidad.setVersion(opcional(version, 40));
        entidad.setProgramadaPara(programadaPara);
        mantenimientoRepository.guardarActualizacion(entidad);
    }

    @Transactional
    public void cambiarEstadoActualizacion(Integer id, String estado) {
        MantenimientoActualizacion entidad = buscarActualizacionAutorizada(id, empresaContext.getEmpresaIdActual());
        String nuevo = validarOpcion(estado, "PLANIFICADA", "EN_PROGRESO", "COMPLETADA");
        if (nuevo.equals(entidad.getEstado())) return;
        boolean completada = "COMPLETADA".equals(nuevo);
        entidad.setCompletadaPorId(completada ? usuarioActualId() : null);
        entidad.setFechaFinalizacion(completada ? LocalDateTime.now(ZONA) : null);
        entidad.setEstado(nuevo);
        mantenimientoRepository.guardarActualizacion(entidad);
    }
}
