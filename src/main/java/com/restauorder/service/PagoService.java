package com.restauorder.service;

import static com.restauorder.service.Validaciones.validarId;
import static com.restauorder.service.Validaciones.limpiarTexto;

import com.restauorder.domain.Mesa;
import com.restauorder.domain.Pago;
import com.restauorder.domain.Pedido;
import com.restauorder.repository.MesaRepository;
import com.restauorder.repository.PagoRepository;
import com.restauorder.repository.PedidoRepository;
import com.restauorder.repository.SucursalRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PagoService {

    private final PagoRepository pagoRepository;
    private final PedidoRepository pedidoRepository;
    private final MesaRepository mesaRepository;
    private final SucursalRepository sucursalRepository;
    private final Validator validator;
    private final EmpresaService empresaContext;

    @PersistenceContext
    private EntityManager entityManager;

    // Obtener todos los pagos.
    @Transactional(readOnly = true)
    public List<Pago> getPagos() {
        return pagoRepository.findByPedido_Sucursal_Empresa_Id(empresaContext.getEmpresaIdActual()).stream()
                .filter(p -> empresaContext.esSucursalGerenteActual(p.getPedido().getSucursal().getId())).toList();
    }

    // Obtener un pago por ID.
    @Transactional(readOnly = true)
    public Pago getPago(Integer id) {
        validarId(id);

        return pagoRepository.findByIdAndPedido_Sucursal_Empresa_Id(id, empresaContext.getEmpresaIdActual())
                .filter(p -> empresaContext.esSucursalGerenteActual(p.getPedido().getSucursal().getId()))
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró el pago con ID: " + id
                ));
    }

    // Obtener los pagos de un pedido.
    @Transactional(readOnly = true)
    public List<Pago> getPagosPorPedido(Integer idPedido) {
        validarId(idPedido);

        Pedido pedido = pedidoRepository.findByIdAndSucursal_Empresa_Id(idPedido, empresaContext.getEmpresaIdActual())
                .orElseThrow(() -> new IllegalArgumentException("El pedido no pertenece a la empresa activa."));
        empresaContext.validarSucursalGerente(pedido.getSucursal().getId());
        return pagoRepository.findByPedido_Id(idPedido);
    }

    // Obtener pagos por método.
    @Transactional(readOnly = true)
    public List<Pago> getPagosPorMetodo(String metodoPago) {
        validarMetodo(metodoPago);

        return getPagos().stream().filter(p -> metodoPago.equals(p.getMetodoPago())).toList();
    }

    // Registrar un pago total o parcial.
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Pago registrarPago(
            Integer idPedido,
            String metodoPago,
            BigDecimal monto,
            BigDecimal propina,
            String referencia) {

        validarId(idPedido);
        validarMetodo(metodoPago);

        Pedido pedido = pedidoRepository.findByIdAndSucursal_Empresa_Id(idPedido, empresaContext.getEmpresaIdActual())
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró el pedido."
                ));
        empresaContext.validarSucursalGerente(pedido.getSucursal().getId());

        // Bloquear primero la sucursal para coordinar
        // las operaciones relacionadas con sus mesas.
        sucursalRepository.buscarParaActualizar(
                pedido.getSucursal().getId()
        ).orElseThrow(() -> new IllegalStateException(
                "La sucursal del pedido no existe."
        ));

        // Bloquear y recargar el pedido antes de calcular el saldo.
        entityManager.refresh(
                pedido,
                LockModeType.PESSIMISTIC_WRITE
        );

        if ("CANCELADO".equals(pedido.getEstado())) {
            throw new IllegalStateException(
                    "No se puede pagar un pedido cancelado."
            );
        }

        if ("PAGADO".equals(pedido.getEstado())) {
            throw new IllegalStateException(
                    "Este pedido ya está pagado."
            );
        }

        // Mantener el flujo:
        // PENDIENTE -> EN_PREPARACION -> LISTO -> ENTREGADO -> PAGADO.
        if (!"ENTREGADO".equals(pedido.getEstado())) {
            throw new IllegalStateException(
                    "El pedido debe estar entregado "
                    + "antes de registrar el pago."
            );
        }

        if (pedido.getTotal() == null
                || pedido.getTotal().signum() <= 0) {
            throw new IllegalStateException(
                    "El pedido debe tener un total mayor que cero "
                    + "para registrar un pago."
            );
        }

        // Si no se indica propina, utilizar cero.
        BigDecimal propinaGuardar =
                propina == null ? BigDecimal.ZERO : propina;

        Pago pago = new Pago();

        pago.setPedido(pedido);
        pago.setMetodoPago(metodoPago);
        pago.setMonto(monto);
        pago.setPropina(propinaGuardar);
        pago.setFechaHora(LocalDateTime.now());
        pago.setReferencia(limpiarTexto(referencia));

        // Aplicar las validaciones de Pago.java.
        Set<ConstraintViolation<Pago>> errores =
                validator.validate(pago);

        if (!errores.isEmpty()) {
            throw new IllegalArgumentException(
                    errores.iterator().next().getMessage()
            );
        }

        // Consultar pagos confirmados después de obtener el bloqueo.
        List<Pago> pagosAnteriores =
                pagoRepository.findByPedido_Id(idPedido);

        BigDecimal totalPagado = BigDecimal.ZERO;

        for (Pago pagoAnterior : pagosAnteriores) {
            totalPagado = totalPagado.add(pagoAnterior.getMonto());
        }

        BigDecimal saldoPendiente =
                pedido.getTotal().subtract(totalPagado);

        if (saldoPendiente.signum() <= 0) {
            throw new IllegalStateException(
                    "El pedido no tiene saldo pendiente. "
                    + "Revise sus pagos y su estado."
            );
        }

        if (monto.compareTo(saldoPendiente) > 0) {
            throw new IllegalArgumentException(
                    "El monto supera el saldo pendiente: "
                    + saldoPendiente
            );
        }

        // Guardar importes con dos decimales.
        pago.setMonto(monto.setScale(2));
        pago.setPropina(propinaGuardar.setScale(2));

        Pago pagoGuardado = pagoRepository.saveAndFlush(pago);

        BigDecimal nuevoTotalPagado = totalPagado.add(pago.getMonto());

        // Un pago parcial mantiene el pedido en ENTREGADO.
        if (nuevoTotalPagado.compareTo(pedido.getTotal()) == 0) {

            pedido.setEstado("PAGADO");
            pedidoRepository.saveAndFlush(pedido);

            liberarMesaSiCorresponde(pedido);
        }

        return pagoGuardado;
    }

    // Liberar la mesa si no tiene otros pedidos abiertos.
    private void liberarMesaSiCorresponde(Pedido pedido) {

        if (pedido.getMesa() == null) {
            return;
        }

        Mesa mesa = pedido.getMesa();

        entityManager.refresh(
                mesa,
                LockModeType.PESSIMISTIC_WRITE
        );

        List<Pedido> pedidosSucursal =
                pedidoRepository.findBySucursal_Id(
                        pedido.getSucursal().getId()
                );

        for (Pedido otroPedido : pedidosSucursal) {

            if (otroPedido.getId().equals(pedido.getId())) {
                continue;
            }

            if (otroPedido.getMesa() != null
                    && mesa.getId().equals(otroPedido.getMesa().getId())
                    && !"PAGADO".equals(otroPedido.getEstado())
                    && !"CANCELADO".equals(otroPedido.getEstado())) {
                return;
            }
        }

        // No sobrescribir otros estados, como INACTIVA o RESERVADA.
        if ("OCUPADA".equals(mesa.getEstado())) {
            mesa.setEstado("DISPONIBLE");
            mesaRepository.save(mesa);
        }
    }

    // Validar los métodos permitidos.
    private void validarMetodo(String metodoPago) {

        if (!"EFECTIVO".equals(metodoPago)
                && !"TARJETA".equals(metodoPago)
                && !"SINPE".equals(metodoPago)
                && !"TRANSFERENCIA".equals(metodoPago)) {
            throw new IllegalArgumentException(
                    "El método de pago no es válido."
            );
        }
    }
}
