package com.restauorder.service;

import com.restauorder.domain.Factura;
import com.restauorder.domain.Pedido;
import com.restauorder.repository.FacturaRepository;
import com.restauorder.repository.PedidoRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FacturaService {

    private final FacturaRepository facturaRepository;
    private final PedidoRepository pedidoRepository;
    private final Validator validator;

    // Obtener todas las facturas.
    @Transactional(readOnly = true)
    public List<Factura> getFacturas() {
        return facturaRepository.findAll();
    }

    // Obtener una factura por ID.
    @Transactional(readOnly = true)
    public Factura getFactura(Integer id) {
        validarId(id);

        return facturaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró la factura con ID: " + id
                ));
    }

    // Obtener la factura de un pedido.
    @Transactional(readOnly = true)
    public Factura getFacturaPorPedido(Integer idPedido) {
        validarId(idPedido);

        return facturaRepository.findByPedido_Id(idPedido)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Este pedido todavía no tiene una factura."
                ));
    }

    // Obtener una factura por su número.
    @Transactional(readOnly = true)
    public Factura getFacturaPorNumero(String numeroFactura) {

        if (numeroFactura == null || numeroFactura.isBlank()) {
            throw new IllegalArgumentException(
                    "Debe indicar el número de factura."
            );
        }

        return facturaRepository
                .findByNumeroFactura(numeroFactura.trim())
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró la factura indicada."
                ));
    }

    // Obtener facturas por estado.
    @Transactional(readOnly = true)
    public List<Factura> getFacturasPorEstado(String estado) {

        if (!"EMITIDA".equals(estado)
                && !"ANULADA".equals(estado)) {
            throw new IllegalArgumentException(
                    "El estado debe ser EMITIDA o ANULADA."
            );
        }

        return facturaRepository.findByEstado(estado);
    }

    // Generar una factura para un pedido pagado.
    @Transactional
    public Factura generarFactura(Integer idPedido) {

        validarId(idPedido);

        Pedido pedido = pedidoRepository.findById(idPedido)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró el pedido."
                ));

        if (!"PAGADO".equals(pedido.getEstado())) {
            throw new IllegalStateException(
                    "Solamente se pueden facturar pedidos pagados."
            );
        }

        // Incluye las facturas anuladas, porque la base de datos
        // permite solamente una factura por pedido.
        if (facturaRepository.existsByPedido_Id(idPedido)) {
            throw new IllegalStateException(
                    "Este pedido ya tiene una factura registrada."
            );
        }

        Factura factura = new Factura();

        factura.setPedido(pedido);
        factura.setNumeroFactura(generarNumeroFactura());
        factura.setFechaHora(LocalDateTime.now());
        factura.setSubtotal(pedido.getSubtotal());
        factura.setImpuesto(pedido.getImpuesto());
        factura.setTotal(pedido.getTotal());
        factura.setEstado("EMITIDA");

        // Validar los campos declarados en Factura.java.
        Set<ConstraintViolation<Factura>> errores =
                validator.validate(factura);

        if (!errores.isEmpty()) {
            throw new IllegalArgumentException(
                    errores.iterator().next().getMessage()
            );
        }

        // Comprobar la coherencia de los totales del pedido.
        if (factura.getSubtotal()
                .add(factura.getImpuesto())
                .compareTo(factura.getTotal()) != 0) {
            throw new IllegalStateException(
                    "Los totales del pedido son inconsistentes. "
                    + "El total debe ser igual al subtotal más el impuesto."
            );
        }

        try {
            return facturaRepository.saveAndFlush(factura);

        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(
                    "No se pudo generar la factura. "
                    + "El pedido podría haber sido facturado "
                    + "por otra solicitud o existir un conflicto de datos.",
                    e
            );
        }
    }

    // Anular una factura.
    @Transactional
    public Factura anularFactura(Integer id) {

        validarId(id);

        Factura factura = facturaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró la factura con ID: " + id
                ));

        if (!"EMITIDA".equals(factura.getEstado())) {
            throw new IllegalStateException(
                    "Solo se pueden anular facturas en estado EMITIDA."
            );
        }

        factura.setEstado("ANULADA");

        return facturaRepository.saveAndFlush(factura);
    }

    // Generar un número sin depender de la hora de creación.
    private String generarNumeroFactura() {
        return "FAC-" + UUID.randomUUID().toString();
    }

    // Validar identificadores.
    private void validarId(Integer id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Debe indicar un ID válido."
            );
        }
    }
}