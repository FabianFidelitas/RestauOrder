package com.restauorder.service;

import static com.restauorder.service.Validaciones.validarId;
import static com.restauorder.service.Validaciones.limpiarTexto;

import com.restauorder.domain.*;
import com.restauorder.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final DetallePedidoRepository detallePedidoRepository;
    private final InventarioRepository inventarioRepository;
    private final MovimientoInventarioRepository movimientoInventarioRepository;
    private final SucursalRepository sucursalRepository;
    private final EmpleadoRepository empleadoRepository;
    private final ClienteRepository clienteRepository;
    private final ProductoRepository productoRepository;
    private final MesaRepository mesaRepository;
    private final PagoRepository pagoRepository;
    private final EmpresaService empresaContext;

    @PersistenceContext
    private EntityManager entityManager;

    // Obtener todos los pedidos.
    @Transactional(readOnly = true)
    public List<Pedido> getPedidos() {
        if (empresaContext.esGerente()) {
            return pedidoRepository.findBySucursal_IdAndSucursal_Empresa_Id(
                    empresaContext.getSucursalGerenteActualId(), empresaContext.getEmpresaIdActual());
        }
        return pedidoRepository.findBySucursal_Empresa_Id(empresaContext.getEmpresaIdActual());
    }

    // Obtener un pedido por ID.
    @Transactional(readOnly = true)
    public Optional<Pedido> getPedido(Integer id) {
        validarId(id);
        return pedidoRepository.findByIdAndSucursal_Empresa_Id(id, empresaContext.getEmpresaIdActual())
                .filter(p -> empresaContext.esSucursalGerenteActual(p.getSucursal().getId()));
    }

    // Obtener pedidos por estado.
    @Transactional(readOnly = true)
    public List<Pedido> getPedidosPorEstado(String estado) {
        validarEstado(estado);
        return getPedidos().stream().filter(p -> estado.equals(p.getEstado())).toList();
    }

    // Obtener pedidos de un cliente.
    @Transactional(readOnly = true)
    public List<Pedido> getPedidosPorCliente(Integer clienteId) {
        validarId(clienteId);
        clienteRepository.findByIdAndEmpresa_Id(clienteId, empresaContext.getEmpresaIdActual())
                .orElseThrow(() -> new IllegalArgumentException("El cliente no pertenece a la empresa activa."));
        return pedidoRepository.findByCliente_IdAndSucursal_Empresa_IdOrderByFechaHoraDesc(
                clienteId, empresaContext.getEmpresaIdActual()).stream()
                .filter(p -> empresaContext.esSucursalGerenteActual(p.getSucursal().getId())).toList();
    }

    // Obtener pedidos de una sucursal.
    @Transactional(readOnly = true)
    public List<Pedido> getPedidosPorSucursal(Integer sucursalId) {
        validarId(sucursalId);
        empresaContext.validarSucursalGerente(sucursalId);
        sucursalRepository.findByIdAndEmpresa_Id(sucursalId, empresaContext.getEmpresaIdActual())
                .orElseThrow(() -> new IllegalArgumentException("La sucursal no pertenece a la empresa activa."));
        return pedidoRepository.findBySucursal_IdAndSucursal_Empresa_Id(
                sucursalId, empresaContext.getEmpresaIdActual());
    }

    // Obtener pedidos de una empresa.
    @Transactional(readOnly = true)
    public List<Pedido> getPedidosPorEmpresa(Integer empresaId) {
        validarId(empresaId);
        empresaContext.validarEmpresa(empresaId);
        return pedidoRepository.findBySucursal_Empresa_Id(empresaId).stream()
                .filter(p -> empresaContext.esSucursalGerenteActual(p.getSucursal().getId())).toList();
    }

    // Obtener pedidos por empresa y estado.
    @Transactional(readOnly = true)
    public List<Pedido> getPedidosPorEmpresaYEstado(
            Integer empresaId,
            String estado) {

        validarId(empresaId);
        empresaContext.validarEmpresa(empresaId);
        validarEstado(estado);

        return pedidoRepository.findBySucursal_Empresa_IdAndEstado(
                empresaId,
                estado
        ).stream().filter(p -> empresaContext.esSucursalGerenteActual(p.getSucursal().getId())).toList();
    }

    // Registrar un pedido nuevo.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Pedido registrarPedido(Pedido pedido) {

        if (pedido == null) {
            throw new IllegalArgumentException(
                    "Debe proporcionar los datos del pedido."
            );
        }

        if (pedido.getId() != null) {
            throw new IllegalArgumentException(
                    "Este método solamente permite registrar pedidos nuevos."
            );
        }

        if (pedido.getSucursal() == null
                || pedido.getSucursal().getId() == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar una sucursal."
            );
        }

        empresaContext.validarSucursalGerente(pedido.getSucursal().getId());

        if (pedido.getEmpleado() == null
                || pedido.getEmpleado().getId() == null) {
            throw new IllegalArgumentException(
                    "Debe indicar el empleado responsable."
            );
        }

        if (pedido.getDetalles() == null
                || pedido.getDetalles().isEmpty()) {
            throw new IllegalArgumentException(
                    "El pedido debe tener al menos un producto."
            );
        }

        if (!"SALON".equals(pedido.getTipo())
                && !"LLEVAR".equals(pedido.getTipo())
                && !"DOMICILIO".equals(pedido.getTipo())) {
            throw new IllegalArgumentException(
                    "El tipo de pedido no es válido."
            );
        }

        // Bloquear la sucursal antes de trabajar con sus mesas.
        Sucursal sucursal = sucursalRepository
                .buscarParaActualizarPorEmpresa(
                        pedido.getSucursal().getId(), empresaContext.getEmpresaIdActual())
                .orElseThrow(() -> new IllegalArgumentException(
                        "La sucursal seleccionada no existe en la empresa activa."
                ));

        if (!sucursal.isActiva()
                || !sucursal.getEmpresa().isActiva()) {
            throw new IllegalArgumentException(
                    "La sucursal y su empresa deben estar activas."
            );
        }

        Integer empresaId = sucursal.getEmpresa().getId();
        empresaContext.validarEmpresa(empresaId);

        Empleado empleado = empleadoRepository
                .findByIdAndSucursal_Empresa_Id(pedido.getEmpleado().getId(), empresaId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El empleado seleccionado no existe en la empresa activa."
                ));

        if (!empleado.isActivo()) {
            throw new IllegalArgumentException(
                    "El empleado seleccionado está inactivo."
            );
        }

        if (!Objects.equals(
                sucursal.getId(),
                empleado.getSucursal().getId())) {
            throw new IllegalArgumentException(
                    "El empleado no pertenece a la sucursal seleccionada."
            );
        }

        // Recuperar el cliente, si fue seleccionado.
        Cliente cliente = null;

        if (pedido.getCliente() != null
                && pedido.getCliente().getId() != null) {

            cliente = clienteRepository
                    .findByIdAndEmpresa_Id(pedido.getCliente().getId(), empresaId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "El cliente seleccionado no existe en la empresa activa."
                    ));

            if (!Objects.equals(
                    empresaId,
                    cliente.getEmpresa().getId())) {
                throw new IllegalArgumentException(
                        "El cliente no pertenece a la empresa seleccionada."
                );
            }
        }

        // Los pedidos de salón requieren una mesa disponible.
        Mesa mesa = null;

        if ("SALON".equals(pedido.getTipo())) {

            if (pedido.getMesa() == null
                    || pedido.getMesa().getId() == null) {
                throw new IllegalArgumentException(
                        "Debe seleccionar una mesa para el pedido de salón."
                );
            }

            mesa = mesaRepository.findByIdAndSucursal_Empresa_Id(pedido.getMesa().getId(), empresaId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "La mesa seleccionada no existe."
                    ));

            entityManager.refresh(
                    mesa,
                    LockModeType.PESSIMISTIC_WRITE
            );

            if (!Objects.equals(
                    sucursal.getId(),
                    mesa.getSucursal().getId())) {
                throw new IllegalArgumentException(
                        "La mesa no pertenece a la sucursal seleccionada."
                );
            }

            if (!"DISPONIBLE".equals(mesa.getEstado())
                    || tieneOtrosPedidosAbiertos(mesa, null)) {
                throw new IllegalStateException(
                        "La mesa seleccionada no está disponible."
                );
            }

        } else if (pedido.getMesa() != null
                && pedido.getMesa().getId() != null) {
            throw new IllegalArgumentException(
                    "Los pedidos para llevar o domicilio no utilizan mesa."
            );
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal impuesto = BigDecimal.ZERO;

        List<DetallePedido> detallesGuardar = new ArrayList<>();

        for (DetallePedido detalle : pedido.getDetalles()) {

            if (detalle == null) {
                throw new IllegalArgumentException(
                        "El pedido contiene un detalle vacío."
                );
            }

            if (detalle.getId() != null) {
                throw new IllegalArgumentException(
                        "Los detalles de un pedido nuevo no deben tener ID."
                );
            }

            if (detalle.getProducto() == null
                    || detalle.getProducto().getId() == null) {
                throw new IllegalArgumentException(
                        "Todos los detalles deben tener un producto."
                );
            }

            Producto producto = productoRepository
                    .findByIdAndEmpresa_Id(detalle.getProducto().getId(), empresaId)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Uno de los productos seleccionados no existe."
                    ));

            if (!producto.isActivo()) {
                throw new IllegalArgumentException(
                        "El producto " + producto.getNombre()
                        + " está inactivo."
                );
            }

            if (!Objects.equals(
                    empresaId,
                    producto.getEmpresa().getId())) {
                throw new IllegalArgumentException(
                        "El producto " + producto.getNombre()
                        + " no pertenece a la empresa seleccionada."
                );
            }

            if (detalle.getCantidad() == null
                    || detalle.getCantidad() <= 0) {
                throw new IllegalArgumentException(
                        "La cantidad debe ser mayor que cero."
                );
            }

            String notas = limpiarTexto(detalle.getNotas());

            if (notas != null && notas.length() > 255) {
                throw new IllegalArgumentException(
                        "Las notas no pueden superar los 255 caracteres."
                );
            }

            // Utilizar el precio y el impuesto de la base de datos.
            BigDecimal precio = validarImporte(
                    producto.getPrecio(),
                    "El precio del producto"
            );

            BigDecimal porcentaje = producto.getImpuestoPct();

            if (porcentaje == null
                    || porcentaje.signum() < 0
                    || porcentaje.compareTo(
                            new BigDecimal("100")) > 0) {
                throw new IllegalArgumentException(
                        "El producto " + producto.getNombre()
                        + " tiene un impuesto inválido."
                );
            }

            BigDecimal subtotalDetalle = precio.multiply(
                    BigDecimal.valueOf(detalle.getCantidad())
            );

            BigDecimal impuestoDetalle = subtotalDetalle
                    .multiply(porcentaje)
                    .divide(
                            new BigDecimal("100"),
                            2,
                            RoundingMode.HALF_UP
                    );

            subtotal = subtotal.add(subtotalDetalle);
            impuesto = impuesto.add(impuestoDetalle);

            DetallePedido detalleGuardar = new DetallePedido();

            detalleGuardar.setProducto(producto);
            detalleGuardar.setCantidad(detalle.getCantidad());
            detalleGuardar.setPrecioUnitario(precio);
            detalleGuardar.setNotas(notas);

            detallesGuardar.add(detalleGuardar);
        }

        subtotal = validarImporte(subtotal, "El subtotal");
        impuesto = validarImporte(impuesto, "El impuesto");

        BigDecimal total = validarImporte(
                subtotal.add(impuesto),
                "El total"
        );

        // El flujo de pagos actual requiere un total positivo.
        if (total.signum() == 0) {
            throw new IllegalArgumentException(
                    "El total del pedido debe ser mayor que cero."
            );
        }

        // Crear un registro nuevo con los datos validados.
        Pedido pedidoGuardar = new Pedido();

        pedidoGuardar.setSucursal(sucursal);
        pedidoGuardar.setEmpleado(empleado);
        pedidoGuardar.setCliente(cliente);
        pedidoGuardar.setMesa(mesa);
        pedidoGuardar.setTipo(pedido.getTipo());
        pedidoGuardar.setEstado("PENDIENTE");
        pedidoGuardar.setFechaHora(LocalDateTime.now());
        pedidoGuardar.setSubtotal(subtotal);
        pedidoGuardar.setImpuesto(impuesto);
        pedidoGuardar.setTotal(total);
        pedidoGuardar.setInventarioDescontado(false);

        validarDisponibilidad(sucursal.getId(), cantidadesPorProducto(detallesGuardar, empresaId), 0);
        pedidoRepository.save(pedidoGuardar);

        for (DetallePedido detalle : detallesGuardar) {
            detalle.setPedido(pedidoGuardar);
            detallePedidoRepository.save(detalle);
        }

        pedidoGuardar.setDetalles(detallesGuardar);

        if (mesa != null) {
            mesa.setEstado("OCUPADA");
            mesaRepository.save(mesa);
        }
        return pedidoGuardar;
    }

    /** Registra un pedido desde el portal del cliente y asigna un mesero activo de la sucursal.
     * El esquema exige empleado_id; la asignación se realiza en servidor, nunca desde el formulario.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Pedido registrarPedidoCliente(Pedido pedido, Cliente cliente) {
        if (pedido == null || pedido.getSucursal() == null || pedido.getSucursal().getId() == null) {
            throw new IllegalArgumentException("Debe seleccionar una sucursal válida.");
        }
        if (cliente == null || cliente.getId() == null) {
            throw new IllegalArgumentException("La cuenta no tiene un perfil de cliente asociado.");
        }
        Integer sucursalId = pedido.getSucursal().getId();
        Empleado responsable = empleadoRepository.findBySucursal_IdAndRolAndSucursal_Empresa_Id(
                        sucursalId, "MESERO", empresaContext.getEmpresaIdActual())
                .stream()
                .filter(Empleado::isActivo)
                .min(java.util.Comparator.comparing(Empleado::getId))
                .orElseThrow(() -> new IllegalStateException(
                        "La sucursal no tiene un mesero activo para recibir pedidos."));
        pedido.setEmpleado(responsable);
        pedido.setCliente(cliente);
        pedido.setMesa(null);
        pedido.setTipo("LLEVAR");
        return registrarPedido(pedido);
    }

    // Cambiar el estado respetando el flujo del pedido.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void cambiarEstado(Integer id, String nuevoEstado) {

        validarId(id);

        Pedido pedido = obtenerParaActualizar(id);
        String estadoActual = pedido.getEstado();

        if ("CANCELADO".equals(nuevoEstado)) {

            if (!"PENDIENTE".equals(estadoActual)
                    || pedido.isInventarioDescontado()) {
                throw new IllegalStateException(
                        "Solo se pueden cancelar pedidos pendientes "
                        + "sin inventario descontado."
                );
            }

            verificarSinPagos(pedido.getId());

        } else if ("EN_PREPARACION".equals(nuevoEstado)) {

            if (!"PENDIENTE".equals(estadoActual)) {
                throw new IllegalStateException(
                        "El pedido debe estar pendiente "
                        + "para pasar a preparación."
                );
            }

            descontarInventario(pedido);

        } else if ("LISTO".equals(nuevoEstado)) {

            if (!"EN_PREPARACION".equals(estadoActual)) {
                throw new IllegalStateException(
                        "El pedido debe estar en preparación "
                        + "para marcarlo como listo."
                );
            }

        } else if ("ENTREGADO".equals(nuevoEstado)) {

            if (!"LISTO".equals(estadoActual)) {
                throw new IllegalStateException(
                        "El pedido debe estar listo "
                        + "para marcarlo como entregado."
                );
            }

        } else {
            throw new IllegalArgumentException(
                    "La transición seleccionada no está permitida. "
                    + "El estado PAGADO se asigna desde los pagos."
            );
        }

        pedido.setEstado(nuevoEstado);
        pedidoRepository.saveAndFlush(pedido);

        if ("CANCELADO".equals(nuevoEstado)) {
            liberarMesaSiCorresponde(pedido);
        }
    }

    // La sucursal ya está bloqueada tanto al registrar como al iniciar la preparación.
    private void validarDisponibilidad(Integer sucursalId, Map<Integer, Integer> cantidades, int excluirPedidoId) {
        var disponibles = inventarioRepository.disponiblesParaPedido(sucursalId, excluirPedidoId);
        for (var entrada : cantidades.entrySet()) {
            int unidades = disponibles.getOrDefault(entrada.getKey(), 0);
            if (entrada.getValue() > unidades) {
                String nombre = productoRepository.getReferenceById(entrada.getKey()).getNombre();
                throw new IllegalStateException("Stock insuficiente para " + nombre
                        + ". Unidades disponibles en esta sucursal: " + unidades + ".");
            }
        }
    }

    private Map<Integer, Integer> cantidadesPorProducto(List<DetallePedido> detalles, Integer empresaId) {
        // Agrupar productos repetidos y procesarlos por ID.
        Map<Integer, Integer> cantidades = new TreeMap<>();

        for (DetallePedido detalle : detalles) {

            if (detalle.getCantidad() == null
                    || detalle.getCantidad() <= 0) {
                throw new IllegalStateException(
                        "El pedido contiene una cantidad inválida."
                );
            }

            Producto producto = detalle.getProducto();

            if (!Objects.equals(
                    empresaId,
                    producto.getEmpresa().getId())) {
                throw new IllegalStateException(
                        "Un producto del pedido pertenece a otra empresa."
                );
            }

            Integer productoId = producto.getId();

            long cantidadTotal = (long) cantidades.getOrDefault(
                    productoId,
                    0
            ) + detalle.getCantidad();

            if (cantidadTotal > Integer.MAX_VALUE) {
                throw new IllegalStateException(
                        "La cantidad acumulada de un producto "
                        + "supera el máximo permitido."
                );
            }

            cantidades.put(productoId, (int) cantidadTotal);
        }

        return cantidades;
    }

    // Descontar inventario al comenzar la preparación.
    private void descontarInventario(Pedido pedido) {

        if (pedido.isInventarioDescontado()) {
            throw new IllegalStateException(
                    "El inventario de este pedido ya fue descontado."
            );
        }

        List<DetallePedido> detalles =
                detallePedidoRepository.findByPedido_Id(pedido.getId());

        if (detalles.isEmpty()) {
            throw new IllegalStateException(
                    "El pedido no tiene productos registrados."
            );
        }

        Map<Integer, Integer> cantidades = cantidadesPorProducto(detalles, pedido.getSucursal().getEmpresa().getId());
        validarDisponibilidad(pedido.getSucursal().getId(), cantidades, pedido.getId());

        for (Map.Entry<Integer, Integer> entrada
                : cantidades.entrySet()) {

            Integer productoId = entrada.getKey();
            Integer cantidad = entrada.getValue();

            Inventario inventario = inventarioRepository
                    .buscarParaActualizar(
                            pedido.getSucursal().getId(),
                            productoId
                    )
                    .orElseThrow(() -> new IllegalStateException(
                            "No existe inventario para el producto con ID: "
                            + productoId
                    ));

            entityManager.refresh(
                    inventario,
                    LockModeType.PESSIMISTIC_WRITE
            );

            if (inventario.getExistencias() < cantidad) {
                throw new IllegalStateException(
                        "Existencias insuficientes para el producto: "
                        + inventario.getProducto().getNombre()
                );
            }

            int stockAnterior = inventario.getExistencias();
            int stockNuevo = stockAnterior - cantidad;

            inventario.setExistencias(stockNuevo);
            inventarioRepository.save(inventario);

            MovimientoInventario movimiento =
                    new MovimientoInventario();

            movimiento.setInventario(inventario);
            movimiento.setEmpleado(pedido.getEmpleado());
            movimiento.setPedido(pedido);
            movimiento.setTipo("SALIDA_PEDIDO");
            movimiento.setCantidad(cantidad);
            movimiento.setStockAnterior(stockAnterior);
            movimiento.setStockNuevo(stockNuevo);
            movimiento.setFechaHora(LocalDateTime.now());
            movimiento.setObservacion(
                    "Salida por pedido #" + pedido.getId()
            );

            movimientoInventarioRepository.save(movimiento);
        }

        // Si falla cualquier producto, la transacción revierte
        // todos los descuentos y movimientos anteriores.
        pedido.setInventarioDescontado(true);
    }

    // Eliminar un pedido pendiente que no tenga pagos.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void delete(Integer id) {

        validarId(id);

        Pedido pedido = obtenerParaActualizar(id);

        if (!"PENDIENTE".equals(pedido.getEstado())
                || pedido.isInventarioDescontado()) {
            throw new IllegalStateException(
                    "Solo se pueden eliminar pedidos pendientes "
                    + "sin inventario descontado."
            );
        }

        verificarSinPagos(id);

        try {
            List<DetallePedido> detalles =
                    detallePedidoRepository.findByPedido_Id(id);

            detallePedidoRepository.deleteAll(detalles);
            detallePedidoRepository.flush();

            pedidoRepository.delete(pedido);
            pedidoRepository.flush();

            liberarMesaSiCorresponde(pedido);

        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(
                    "No se puede eliminar el pedido "
                    + "porque tiene registros asociados.",
                    e
            );
        }
    }

    // Mantener el mismo orden de bloqueo que PagoService:
    // primero sucursal y después pedido.
    private Pedido obtenerParaActualizar(Integer id) {

        Pedido pedido = pedidoRepository.findByIdAndSucursal_Empresa_Id(id, empresaContext.getEmpresaIdActual())
                .filter(p -> empresaContext.esSucursalGerenteActual(p.getSucursal().getId()))
                .orElseThrow(() -> new IllegalArgumentException(
                        "El pedido con ID " + id + " no existe."
                ));

        sucursalRepository.buscarParaActualizar(
                pedido.getSucursal().getId()
        ).orElseThrow(() -> new IllegalStateException(
                "La sucursal del pedido no existe."
        ));

        entityManager.refresh(
                pedido,
                LockModeType.PESSIMISTIC_WRITE
        );

        return pedido;
    }

    // Comprobar que no existan pagos antes de cancelar o eliminar.
    private void verificarSinPagos(Integer idPedido) {

        if (!pagoRepository.findByPedido_Id(idPedido).isEmpty()) {
            throw new IllegalStateException(
                    "El pedido tiene pagos registrados. "
                    + "No se puede cancelar ni eliminar mediante esta operación."
            );
        }
    }

    // Liberar la mesa cuando no tenga otros pedidos abiertos.
    private void liberarMesaSiCorresponde(Pedido pedido) {

        if (pedido.getMesa() == null) {
            return;
        }

        Mesa mesa = pedido.getMesa();

        entityManager.refresh(
                mesa,
                LockModeType.PESSIMISTIC_WRITE
        );

        if (tieneOtrosPedidosAbiertos(mesa, pedido.getId())) {
            return;
        }

        if ("OCUPADA".equals(mesa.getEstado())) {
            mesa.setEstado("DISPONIBLE");
            mesaRepository.save(mesa);
        }
    }

    // Buscar pedidos sin pagar ni cancelar en una mesa.
    private boolean tieneOtrosPedidosAbiertos(
            Mesa mesa,
            Integer idExcluir) {

        List<Pedido> pedidos = pedidoRepository.findBySucursal_Id(
                mesa.getSucursal().getId()
        );

        for (Pedido pedido : pedidos) {

            if (Objects.equals(pedido.getId(), idExcluir)) {
                continue;
            }

            if (pedido.getMesa() != null
                    && mesa.getId().equals(pedido.getMesa().getId())
                    && !"PAGADO".equals(pedido.getEstado())
                    && !"CANCELADO".equals(pedido.getEstado())) {
                return true;
            }
        }

        return false;
    }

    // Validar estados para las consultas.
    private void validarEstado(String estado) {

        if (!"PENDIENTE".equals(estado)
                && !"EN_PREPARACION".equals(estado)
                && !"LISTO".equals(estado)
                && !"ENTREGADO".equals(estado)
                && !"PAGADO".equals(estado)
                && !"CANCELADO".equals(estado)) {
            throw new IllegalArgumentException(
                    "El estado del pedido no es válido."
            );
        }
    }

    // Validar importes compatibles con DECIMAL(12,2).
    private BigDecimal validarImporte(
            BigDecimal importe,
            String campo) {

        if (importe == null || importe.signum() < 0) {
            throw new IllegalArgumentException(
                    campo + " debe ser mayor o igual a cero."
            );
        }

        BigDecimal resultado;

        try {
            resultado = importe.setScale(
                    2,
                    RoundingMode.UNNECESSARY
            );
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException(
                    campo + " no puede tener más de dos decimales."
            );
        }

        if (resultado.compareTo(
                new BigDecimal("9999999999.99")) > 0) {
            throw new IllegalArgumentException(
                    campo + " supera el máximo permitido."
            );
        }

        return resultado;
    }
}
