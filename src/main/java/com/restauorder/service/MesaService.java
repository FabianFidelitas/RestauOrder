package com.restauorder.service;

import static com.restauorder.service.Validaciones.validarId;

import com.restauorder.domain.Mesa;
import com.restauorder.domain.Pedido;
import com.restauorder.domain.Sucursal;
import com.restauorder.repository.MesaRepository;
import com.restauorder.repository.PedidoRepository;
import com.restauorder.repository.SucursalRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MesaService {

    private final MesaRepository mesaRepository;
    private final SucursalRepository sucursalRepository;
    private final PedidoRepository pedidoRepository;
    private final EmpresaService empresaContext;

    @PersistenceContext
    private EntityManager entityManager;

    // Obtener todas las mesas.
    @Transactional(readOnly = true)
    public List<Mesa> getMesas() {
        if (empresaContext.esGerente()) {
            return mesaRepository.findBySucursal_Id(empresaContext.getSucursalGerenteActualId());
        }
        return mesaRepository.findBySucursal_Empresa_Id(empresaContext.getEmpresaIdActual());
    }

    // Obtener una mesa por ID.
    @Transactional(readOnly = true)
    public Mesa getMesa(Integer id) {
        validarId(id);

        return mesaRepository.findByIdAndSucursal_Empresa_Id(id, empresaContext.getEmpresaIdActual())
                .filter(m -> empresaContext.esSucursalGerenteActual(m.getSucursal().getId()))
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró la mesa con ID: " + id
                ));
    }

    // Obtener las mesas de una sucursal.
    @Transactional(readOnly = true)
    public List<Mesa> getMesasPorSucursal(Integer idSucursal) {
        validarId(idSucursal);

        validarSucursalEmpresa(idSucursal);
        return mesaRepository.findBySucursal_Id(idSucursal);
    }

    // Obtener mesas por sucursal y estado.
    @Transactional(readOnly = true)
    public List<Mesa> getMesasPorSucursalYEstado(
            Integer idSucursal,
            String estado) {

        validarId(idSucursal);
        validarEstado(estado);

        validarSucursalEmpresa(idSucursal);
        return mesaRepository.findBySucursal_IdAndEstado(idSucursal, estado);
    }

    // Registrar o modificar una mesa.
    @Transactional
    public Mesa save(Mesa mesa) {

        if (mesa == null) {
            throw new IllegalArgumentException(
                    "Debe proporcionar los datos de la mesa."
            );
        }

        if (mesa.getSucursal() == null
                || mesa.getSucursal().getId() == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar una sucursal."
            );
        }

        Integer idSucursal = mesa.getSucursal().getId();
        validarId(idSucursal);
        empresaContext.validarSucursalGerente(idSucursal);

        if (mesa.getNumero() == null || mesa.getNumero() <= 0) {
            throw new IllegalArgumentException(
                    "El número de mesa debe ser mayor que cero."
            );
        }

        if (mesa.getCapacidad() == null || mesa.getCapacidad() <= 0) {
            throw new IllegalArgumentException(
                    "La capacidad debe ser mayor que cero."
            );
        }

        validarEstado(mesa.getEstado());

        Mesa mesaGuardar;

        if (mesa.getId() == null) {

            Sucursal sucursal = sucursalRepository
                    .findByIdAndEmpresa_Id(idSucursal, empresaContext.getEmpresaIdActual())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "La sucursal seleccionada no existe."
                    ));

            mesaGuardar = new Mesa();
            mesaGuardar.setSucursal(sucursal);

        } else {

            validarId(mesa.getId());
            mesaGuardar = obtenerParaActualizar(mesa.getId());

            // Conservar la sucursal para no afectar pedidos anteriores.
            if (!mesaGuardar.getSucursal().getId().equals(idSucursal)) {
                throw new IllegalArgumentException(
                        "No se puede cambiar la sucursal "
                        + "de una mesa existente."
                );
            }

            validarCambioEstado(mesaGuardar, mesa.getEstado());
        }

        // Verificar que el número no esté repetido.
        boolean existe;

        if (mesa.getId() == null) {
            existe = mesaRepository.existsBySucursal_IdAndNumero(
                    idSucursal,
                    mesa.getNumero()
            );
        } else {
            existe = mesaRepository.existsBySucursal_IdAndNumeroAndIdNot(
                    idSucursal,
                    mesa.getNumero(),
                    mesa.getId()
            );
        }

        if (existe) {
            throw new IllegalArgumentException(
                    "Ya existe una mesa con ese número en la sucursal."
            );
        }

        // No reemplazar la lista de pedidos.
        mesaGuardar.setNumero(mesa.getNumero());
        mesaGuardar.setCapacidad(mesa.getCapacidad());
        mesaGuardar.setEstado(mesa.getEstado());

        try {
            return mesaRepository.saveAndFlush(mesaGuardar);

        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(
                    "No se pudo guardar la mesa. "
                    + "Revise que el número no esté repetido "
                    + "en la sucursal y que los datos sean válidos.",
                    e
            );
        }
    }

    // Cambiar el estado de una mesa.
    @Transactional
    public Mesa cambiarEstado(Integer id, String nuevoEstado) {

        validarId(id);
        validarEstado(nuevoEstado);

        Mesa mesa = obtenerParaActualizar(id);

        validarCambioEstado(mesa, nuevoEstado);

        mesa.setEstado(nuevoEstado);

        return mesaRepository.saveAndFlush(mesa);
    }

    // Desactivar una mesa.
    @Transactional
    public Mesa desactivarMesa(Integer id) {

        validarId(id);

        Mesa mesa = obtenerParaActualizar(id);

        validarCambioEstado(mesa, "INACTIVA");

        mesa.setEstado("INACTIVA");

        return mesaRepository.saveAndFlush(mesa);
    }

    // Bloquear primero la sucursal y después la mesa.
    private Mesa obtenerParaActualizar(Integer id) {

        Mesa mesa = mesaRepository.findByIdAndSucursal_Empresa_Id(id, empresaContext.getEmpresaIdActual())
                .filter(m -> empresaContext.esSucursalGerenteActual(m.getSucursal().getId()))
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró la mesa con ID: " + id
                ));

        sucursalRepository.buscarParaActualizar(
                mesa.getSucursal().getId()
        ).orElseThrow(() -> new IllegalStateException(
                "La sucursal de la mesa no existe."
        ));

        // Recargar el estado actual después de obtener el bloqueo.
        entityManager.refresh(
                mesa,
                LockModeType.PESSIMISTIC_WRITE
        );

        return mesa;
    }

    // Una mesa con pedidos abiertos debe permanecer ocupada.
    private void validarCambioEstado(Mesa mesa, String nuevoEstado) {

        if (!"OCUPADA".equals(nuevoEstado)
                && tienePedidosAbiertos(mesa)) {
            throw new IllegalStateException(
                    "La mesa tiene pedidos sin finalizar. "
                    + "Debe permanecer OCUPADA hasta que se paguen "
                    + "o se cancelen."
            );
        }
    }

    // Consultar los pedidos de la sucursal y buscar los de esta mesa.
    private boolean tienePedidosAbiertos(Mesa mesa) {

        List<Pedido> pedidos = pedidoRepository.findBySucursal_Id(
                mesa.getSucursal().getId()
        );

        for (Pedido pedido : pedidos) {

            if (pedido.getMesa() != null
                    && mesa.getId().equals(pedido.getMesa().getId())
                    && !"PAGADO".equals(pedido.getEstado())
                    && !"CANCELADO".equals(pedido.getEstado())) {
                return true;
            }
        }

        return false;
    }

    // Validar los estados permitidos.
    private void validarSucursalEmpresa(Integer idSucursal) {
        empresaContext.validarSucursalGerente(idSucursal);
        Sucursal sucursal = sucursalRepository.findByIdAndEmpresa_Id(
                idSucursal, empresaContext.getEmpresaIdActual())
                .orElseThrow(() -> new IllegalArgumentException("La sucursal no pertenece a la empresa activa."));
    }

    private void validarEstado(String estado) {

        if (!"DISPONIBLE".equals(estado)
                && !"OCUPADA".equals(estado)
                && !"RESERVADA".equals(estado)
                && !"INACTIVA".equals(estado)) {
            throw new IllegalArgumentException(
                    "El estado de la mesa no es válido."
            );
        }
    }

}
