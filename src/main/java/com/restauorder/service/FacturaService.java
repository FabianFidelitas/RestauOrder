package com.restauorder.service;

import static com.restauorder.service.Validaciones.validarId;

import com.restauorder.domain.Factura;
import com.restauorder.domain.Pedido;
import com.restauorder.repository.FacturaRepository;
import com.restauorder.repository.PedidoRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.text.Normalizer;
import java.util.Locale;
import com.restauorder.domain.Sucursal;
import org.springframework.jdbc.core.JdbcTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FacturaService {

    private final FacturaRepository facturaRepository;
    private final PedidoRepository pedidoRepository;
    private final JdbcTemplate jdbc;
    private final Validator validator;
    private final EmpresaService empresaContext;

    @Transactional(readOnly = true)
    public List<Factura> getFacturas() {
        return facturaRepository.findByPedido_Sucursal_Empresa_Id(empresaContext.getEmpresaIdActual()).stream()
                .filter(f -> empresaContext.esSucursalGerenteActual(f.getPedido().getSucursal().getId())).toList();
    }

    @Transactional(readOnly = true)
    public Factura getFactura(Integer id) {
        validarId(id);

        return facturaRepository.findByIdAndPedido_Sucursal_Empresa_Id(id, empresaContext.getEmpresaIdActual())
                .filter(f -> empresaContext.esSucursalGerenteActual(f.getPedido().getSucursal().getId()))
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró la factura con ID: " + id
                ));
    }

    @Transactional(readOnly = true)
    public Factura getFacturaPorPedido(Integer idPedido) {
        validarId(idPedido);

        Pedido pedido = pedidoRepository.findByIdAndSucursal_Empresa_Id(idPedido, empresaContext.getEmpresaIdActual())
                .orElseThrow(() -> new IllegalArgumentException("El pedido no pertenece a la empresa activa."));
        empresaContext.validarSucursalGerente(pedido.getSucursal().getId());
        return facturaRepository.findByPedido_Id(idPedido)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Este pedido todavía no tiene una factura."
                ));
    }

    @Transactional(readOnly = true)
    public Factura getFacturaPorNumero(String numeroFactura) {

        if (numeroFactura == null || numeroFactura.isBlank()) {
            throw new IllegalArgumentException(
                    "Debe indicar el número de factura."
            );
        }

        return facturaRepository
                .findByNumeroFacturaAndPedido_Sucursal_Empresa_Id(
                        numeroFactura.trim(), empresaContext.getEmpresaIdActual())
                .filter(f -> empresaContext.esSucursalGerenteActual(f.getPedido().getSucursal().getId()))
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró la factura indicada."
                ));
    }

    @Transactional(readOnly = true)
    public List<Factura> getFacturasPorEstado(String estado) {

        if (!"EMITIDA".equals(estado)
                && !"ANULADA".equals(estado)) {
            throw new IllegalArgumentException(
                    "El estado debe ser EMITIDA o ANULADA."
            );
        }

        return getFacturas().stream().filter(f -> estado.equals(f.getEstado())).toList();
    }

    @Transactional
    public Factura generarFactura(Integer idPedido) {

        validarId(idPedido);

        Pedido pedido = pedidoRepository.findByIdAndSucursal_Empresa_Id(idPedido, empresaContext.getEmpresaIdActual())
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró el pedido."
                ));
        empresaContext.validarSucursalGerente(pedido.getSucursal().getId());

        if (!"PAGADO".equals(pedido.getEstado())) {
            throw new IllegalStateException(
                    "Solamente se pueden facturar pedidos pagados."
            );
        }

        if (facturaRepository.existsByPedido_Id(idPedido)) {
            throw new IllegalStateException(
                    "Este pedido ya tiene una factura registrada."
            );
        }

        Factura factura = new Factura();

        factura.setPedido(pedido);
        factura.setNumeroFactura(generarNumeroFactura(pedido.getSucursal()));
        factura.setFechaHora(LocalDateTime.now());
        factura.setSubtotal(pedido.getSubtotal());
        factura.setImpuesto(pedido.getImpuesto());
        factura.setTotal(pedido.getTotal());
        factura.setEstado("EMITIDA");

        Set<ConstraintViolation<Factura>> errores =
                validator.validate(factura);

        if (!errores.isEmpty()) {
            throw new IllegalArgumentException(
                    errores.iterator().next().getMessage()
            );
        }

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

    @Transactional
    public Factura anularFactura(Integer id) {

        validarId(id);

        Factura factura = facturaRepository.findByIdAndPedido_Sucursal_Empresa_Id(id, empresaContext.getEmpresaIdActual())
                .filter(f -> empresaContext.esSucursalGerenteActual(f.getPedido().getSucursal().getId()))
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

    private String generarNumeroFactura(Sucursal sucursal) {
        String nombre = sucursal.getNombre();
        String localidad = nombre.substring(nombre.lastIndexOf('·') + 1);
        String prefijo = abreviar(sucursal.getEmpresa().getNombreEmpresa(), "EMP")
                + "-" + abreviar(localidad, "SUC");
        int id = sucursal.getId();

        String crearSerie = "INSERT INTO consecutivo_factura (sucursal_id, prefijo) VALUES (?, ?) "
                + "ON DUPLICATE KEY UPDATE ultimo = ultimo";
        jdbc.update(crearSerie, id, prefijo);
        String avanzar = "UPDATE consecutivo_factura SET ultimo = ultimo + 1 WHERE sucursal_id = ?";
        if (jdbc.update(avanzar, id) == 0) {
            jdbc.update(crearSerie, id, prefijo + "-" + id);
            jdbc.update(avanzar, id);
        }
        return jdbc.queryForObject(
                "SELECT prefijo, ultimo FROM consecutivo_factura WHERE sucursal_id = ? FOR UPDATE",
                (fila, indice) -> String.format(Locale.ROOT, "%s-%06d",
                        fila.getString("prefijo"), fila.getLong("ultimo")), id);
    }

    private static String abreviar(String nombre, String respaldo) {
        String letras = Normalizer.normalize(nombre, Normalizer.Form.NFD)
                .toUpperCase(Locale.ROOT).replaceAll("[^A-Z]", "");
        return letras.isEmpty() ? respaldo : letras.substring(0, Math.min(3, letras.length()));
    }
}
