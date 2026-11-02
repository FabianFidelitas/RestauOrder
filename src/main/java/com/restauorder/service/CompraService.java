package com.restauorder.service;

import com.restauorder.domain.Compra;
import com.restauorder.domain.DetalleCompra;
import com.restauorder.domain.Inventario;
import com.restauorder.domain.MovimientoInventario;
import com.restauorder.repository.CompraRepository;
import com.restauorder.repository.DetalleCompraRepository;
import com.restauorder.repository.InventarioRepository;
import com.restauorder.repository.MovimientoInventarioRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CompraService {

    private final CompraRepository compraRepository;
    private final DetalleCompraRepository detalleCompraRepository;
    private final InventarioRepository inventarioRepository;
    private final MovimientoInventarioRepository movimientoInventarioRepository;

    @Transactional(readOnly = true)
    public List<Compra> getCompras() {
        return compraRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Compra> getCompra(Integer id) {
        return compraRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<Compra> getComprasPorSucursal(Integer sucursalId) {
        return compraRepository.findBySucursal_Id(sucursalId);
    }

    @Transactional(readOnly = true)
    public List<Compra> getComprasPorProveedor(Integer proveedorId) {
        return compraRepository.findByProveedor_Id(proveedorId);
    }

    @Transactional(readOnly = true)
    public List<Compra> getComprasPorEstado(String estado) {
        return compraRepository.findByEstado(estado);
    }

    // Anular una compra que todavía no fue recibida.
    @Transactional
    public void anularCompra(Integer id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Debe indicar un ID válido."
            );
        }

        Compra compra = compraRepository.buscarParaActualizar(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La compra con ID " + id + " no existe."
                ));

        if (!"REGISTRADA".equals(compra.getEstado())) {
            throw new IllegalStateException(
                    "Solo se pueden anular compras en estado REGISTRADA."
            );
        }

        compra.setEstado("ANULADA");
        compraRepository.save(compra);
    }

    @Transactional
    public void registrarCompra(Compra compra) {
        if (compra.getSucursal() == null
                || compra.getProveedor() == null
                || compra.getEmpleado() == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar la sucursal, proveedor y empleado."
            );
        }

        if (compra.getDetalles() == null
                || compra.getDetalles().isEmpty()) {
            throw new IllegalArgumentException(
                    "La compra debe tener al menos un producto."
            );
        }

        // Validar que el proveedor pertenezca a la empresa
        // de la sucursal seleccionada.
        Integer empresaId = compra.getSucursal().getEmpresa().getId();
        if (!Objects.equals(
                empresaId,
                compra.getProveedor().getEmpresa().getId())) {
            throw new IllegalArgumentException(
                    "El proveedor no pertenece a la empresa de la sucursal."
            );
        }

        // Validar que el empleado pertenezca a la sucursal.
        if (!Objects.equals(
                compra.getSucursal().getId(),
                compra.getEmpleado().getSucursal().getId())) {
            throw new IllegalArgumentException(
                    "El empleado no pertenece a la sucursal seleccionada."
            );
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal impuesto = BigDecimal.ZERO;

        // Calcular los importes de la compra.
        for (DetalleCompra detalle : compra.getDetalles()) {
            if (detalle.getProducto() == null) {
                throw new IllegalArgumentException(
                        "Todos los detalles deben tener un producto."
                );
            }
            if (!Objects.equals(
                    empresaId,
                    detalle.getProducto().getEmpresa().getId())) {
                throw new IllegalArgumentException(
                        "Un producto no pertenece a la empresa seleccionada."
                );
            }
            if (detalle.getCantidad() == null
                    || detalle.getCantidad() <= 0) {
                throw new IllegalArgumentException(
                        "La cantidad debe ser mayor que cero."
                );
            }
            if (detalle.getCostoUnitario() == null
                    || detalle.getCostoUnitario().signum() < 0) {
                throw new IllegalArgumentException(
                        "El costo unitario no es válido."
                );
            }

            BigDecimal cantidad = BigDecimal.valueOf(
                    detalle.getCantidad()
            );

            BigDecimal costo = detalle.getCostoUnitario();

            BigDecimal subtotalDetalle = costo.multiply(cantidad);

            BigDecimal impuestoDetalle = subtotalDetalle
                    .multiply(detalle.getProducto().getImpuestoPct())
                    .divide(
                            new BigDecimal("100"),
                            2,
                            RoundingMode.HALF_UP
                    );
            subtotal = subtotal.add(subtotalDetalle);
            impuesto = impuesto.add(impuestoDetalle);
        }

        // Guardar los totales.
        compra.setSubtotal(
                subtotal.setScale(2, RoundingMode.HALF_UP)
        );
        compra.setImpuesto(
                impuesto.setScale(2, RoundingMode.HALF_UP)
        );
        compra.setTotal(
                compra.getSubtotal().add(compra.getImpuesto())
        );
        compra.setFechaHora(LocalDateTime.now());
        compra.setEstado("REGISTRADA");

        // Guardar primero la compra.
        compraRepository.save(compra);

        // Guardar los detalles relacionados.
        for (DetalleCompra detalle : compra.getDetalles()) {
            detalle.setCompra(compra);
            detalleCompraRepository.save(detalle);
        }
    }

    @Transactional
    public void recibirCompra(Integer id) {
        Compra compra = compraRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La compra con ID " + id + " no existe."
                ));
        if ("RECIBIDA".equals(compra.getEstado())) {
            throw new IllegalStateException(
                    "Esta compra ya fue recibida."
            );
        }
        if ("ANULADA".equals(compra.getEstado())) {
            throw new IllegalStateException(
                    "No se puede recibir una compra anulada."
            );
        }

        List<DetalleCompra> detalles
                = detalleCompraRepository.findByCompra_Id(id);
        if (detalles.isEmpty()) {
            throw new IllegalStateException(
                    "La compra no tiene productos registrados."
            );
        }

        // Recorrer los productos de la compra.
        for (DetalleCompra detalle : detalles) {
            Integer sucursalId = compra.getSucursal().getId();
            Integer productoId = detalle.getProducto().getId();

            // Buscar el inventario de la sucursal y producto.
            Inventario inventario = inventarioRepository
                    .findBySucursal_IdAndProducto_Id(
                            sucursalId,
                            productoId
                    )
                    .orElse(null);

            // Si no existe, crear un registro de inventario.
            if (inventario == null) {

                inventario = new Inventario();
                inventario.setSucursal(compra.getSucursal());
                inventario.setProducto(detalle.getProducto());
                inventario.setExistencias(0);
                inventario.setStockMinimo(0);
            }

            // Obtener las existencias anteriores.
            int stockAnterior = inventario.getExistencias();

            // Aumentar las existencias.
            int stockNuevo = stockAnterior + detalle.getCantidad();
            inventario.setExistencias(stockNuevo);
            inventarioRepository.save(inventario);
            // Registrar el movimiento de inventario.
            MovimientoInventario movimiento
                    = new MovimientoInventario();

            movimiento.setInventario(inventario);
            movimiento.setEmpleado(compra.getEmpleado());
            movimiento.setCompra(compra);
            movimiento.setTipo("ENTRADA_COMPRA");
            movimiento.setCantidad(detalle.getCantidad());
            movimiento.setStockAnterior(stockAnterior);
            movimiento.setStockNuevo(stockNuevo);
            movimiento.setFechaHora(LocalDateTime.now());
            movimiento.setObservacion(
                    "Entrada de inventario por recepción de compra."
            );
            movimientoInventarioRepository.save(movimiento);
        }
        // Actualizar el estado de la compra.
        compra.setEstado("RECIBIDA");
        compraRepository.save(compra);
    }

    @Transactional
    public void delete(Integer id) {
        Compra compra = compraRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La compra con ID " + id + " no existe."
                ));
        if (!"REGISTRADA".equals(compra.getEstado())) {
            throw new IllegalStateException(
                    "Solo se pueden eliminar compras registradas que no han sido recibidas."
            );
        }

        try {
            // Eliminar primero los detalles.
            List<DetalleCompra> detalles
                    = detalleCompraRepository.findByCompra_Id(id);

            detalleCompraRepository.deleteAll(detalles);
            detalleCompraRepository.flush();

            // Eliminar la compra.
            compraRepository.delete(compra);
            compraRepository.flush();

        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(
                    "No se puede eliminar la compra porque tiene registros asociados.",
                    e
            );
        }
    }
}
