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

    @Transactional(readOnly = true)
    public List<Pago> getPagos() {
        return pagoRepository.findByPedido_Sucursal_Empresa_Id(empresaContext.getEmpresaIdActual()).stream()
                .filter(p -> empresaContext.esSucursalGerenteActual(p.getPedido().getSucursal().getId())).toList();
    }

    @Transactional(readOnly = true)
    public Pago getPago(Integer id) {
        validarId(id);

        return pagoRepository.findByIdAndPedido_Sucursal_Empresa_Id(id, empresaContext.getEmpresaIdActual())
                .filter(p -> empresaContext.esSucursalGerenteActual(p.getPedido().getSucursal().getId()))
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró el pago con ID: " + id
                ));
    }

    @Transactional(readOnly = true)
    public List<Pago> getPagosPorPedido(Integer idPedido) {
        validarId(idPedido);

        Pedido pedido = pedidoRepository.findByIdAndSucursal_Empresa_Id(idPedido, empresaContext.getEmpresaIdActual())
                .orElseThrow(() -> new IllegalArgumentException("El pedido no pertenece a la empresa activa."));
        empresaContext.validarSucursalGerente(pedido.getSucursal().getId());
        return pagoRepository.findByPedido_Id(idPedido);
    }

    @Transactional(readOnly = true)
    public List<Pago> getPagosPorMetodo(String metodoPago) {
        validarMetodo(metodoPago);

        return getPagos().stream().filter(p -> metodoPago.equals(p.getMetodoPago())).toList();
    }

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

        sucursalRepository.buscarParaActualizar(
                pedido.getSucursal().getId()
        ).orElseThrow(() -> new IllegalStateException(
                "La sucursal del pedido no existe."
        ));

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

        BigDecimal propinaGuardar =
                propina == null ? BigDecimal.ZERO : propina;

        Pago pago = new Pago();

        pago.setPedido(pedido);
        pago.setMetodoPago(metodoPago);
        pago.setMonto(monto);
        pago.setPropina(propinaGuardar);
        pago.setFechaHora(LocalDateTime.now());
        pago.setReferencia(limpiarTexto(referencia));

        Set<ConstraintViolation<Pago>> errores =
                validator.validate(pago);

        if (!errores.isEmpty()) {
            throw new IllegalArgumentException(
                    errores.iterator().next().getMessage()
            );
        }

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

        pago.setMonto(monto.setScale(2));
        pago.setPropina(propinaGuardar.setScale(2));

        Pago pagoGuardado = pagoRepository.saveAndFlush(pago);

        BigDecimal nuevoTotalPagado = totalPagado.add(pago.getMonto());

        if (nuevoTotalPagado.compareTo(pedido.getTotal()) == 0) {

            pedido.setEstado("PAGADO");
            pedidoRepository.saveAndFlush(pedido);

            liberarMesaSiCorresponde(pedido);
        }

        return pagoGuardado;
    }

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

        if ("OCUPADA".equals(mesa.getEstado())) {
            mesa.setEstado("DISPONIBLE");
            mesaRepository.save(mesa);
        }
    }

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
