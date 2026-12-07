package com.restauorder.service;

import static com.restauorder.service.Validaciones.validarId;
import static com.restauorder.service.Validaciones.limpiarTexto;

import com.restauorder.domain.Empleado;
import com.restauorder.domain.Inventario;
import com.restauorder.domain.MovimientoInventario;
import com.restauorder.repository.EmpleadoRepository;
import com.restauorder.repository.InventarioRepository;
import com.restauorder.repository.MovimientoInventarioRepository;
import com.restauorder.repository.SucursalRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class InventarioService {

    private final InventarioRepository inventarioRepository;
    private final MovimientoInventarioRepository movimientoInventarioRepository;
    private final EmpleadoRepository empleadoRepository;
    private final SucursalRepository sucursalRepository;
    private final EmpresaService empresaContext;

    @PersistenceContext
    private EntityManager entityManager;

    @Transactional(readOnly = true)
    public List<Inventario> getInventarios() {
        if (empresaContext.esGerente()) {
            return inventarioRepository.findBySucursal_Id(empresaContext.getSucursalGerenteActualId());
        }
        return inventarioRepository.findBySucursal_Empresa_Id(empresaContext.getEmpresaIdActual());
    }

    @Transactional(readOnly = true)
    public Optional<Inventario> getInventario(Integer id) {
        validarId(id);
        return inventarioRepository.findByIdAndSucursal_Empresa_Id(id, empresaContext.getEmpresaIdActual())
                .filter(i -> empresaContext.esSucursalGerenteActual(i.getSucursal().getId()));
    }

    @Transactional(readOnly = true)
    public List<Inventario> getInventarioPorSucursal(Integer sucursalId) {
        validarId(sucursalId);
        empresaContext.validarSucursalGerente(sucursalId);
        empresaContext.validarSucursalGerente(sucursalId);
        sucursalRepository.findByIdAndEmpresa_Id(sucursalId, empresaContext.getEmpresaIdActual())
                .orElseThrow(() -> new IllegalArgumentException("La sucursal no pertenece a la empresa activa."));
        return inventarioRepository.findBySucursal_IdAndSucursal_Empresa_Id(
                sucursalId, empresaContext.getEmpresaIdActual());
    }

    @Transactional(readOnly = true)
    public List<Inventario> getInventarioPorProducto(Integer productoId) {
        validarId(productoId);
        return getInventarios().stream()
                .filter(i -> i.getProducto() != null && productoId.equals(i.getProducto().getId())).toList();
    }

    @Transactional(readOnly = true)
    public List<Inventario> getInventarioBajoMinimo() {
        if (empresaContext.esGerente()) {
            return inventarioRepository.findInventarioBajoMinimoPorSucursal(empresaContext.getSucursalGerenteActualId());
        }
        return inventarioRepository.findInventarioBajoMinimoPorEmpresa(empresaContext.getEmpresaIdActual());
    }

    @Transactional(readOnly = true)
    public List<Inventario> getInventarioBajoMinimoPorSucursal(
            Integer sucursalId) {

        validarId(sucursalId);

        empresaContext.validarSucursalGerente(sucursalId);
        sucursalRepository.findByIdAndEmpresa_Id(sucursalId, empresaContext.getEmpresaIdActual())
                .orElseThrow(() -> new IllegalArgumentException("La sucursal no pertenece a la empresa activa."));
        return inventarioRepository.findInventarioBajoMinimoPorSucursalYEmpresa(
                sucursalId, empresaContext.getEmpresaIdActual());
    }

    @Transactional
    public void ajustarExistencias(
            Integer idInventario,
            Integer cantidad,
            String tipo,
            Empleado empleado,
            String observacion) {

        validarId(idInventario);

        if (cantidad == null || cantidad <= 0) {
            throw new IllegalArgumentException(
                    "La cantidad debe ser mayor que cero."
            );
        }

        if (!"AJUSTE_ENTRADA".equals(tipo)
                && !"AJUSTE_SALIDA".equals(tipo)) {
            throw new IllegalArgumentException(
                    "El tipo debe ser AJUSTE_ENTRADA o AJUSTE_SALIDA."
            );
        }

        if (empleado == null || empleado.getId() == null) {
            throw new IllegalArgumentException(
                    "Debe seleccionar un empleado."
            );
        }

        Empleado empleadoRegistrado = empleadoRepository
                .findByIdAndSucursal_Empresa_Id(empleado.getId(), empresaContext.getEmpresaIdActual())
                .orElseThrow(() -> new IllegalArgumentException(
                        "El empleado seleccionado no existe en la empresa activa."
                ));
        empresaContext.validarSucursalGerente(empleadoRegistrado.getSucursal().getId());
        if (!empleadoRegistrado.isActivo()) {
            throw new IllegalArgumentException(
                    "El empleado seleccionado está inactivo."
            );
        }

        String observacionLimpia = limpiarTexto(observacion);

        if (observacionLimpia != null
                && observacionLimpia.length() > 255) {
            throw new IllegalArgumentException(
                    "La observación no puede superar los 255 caracteres."
            );
        }

        Inventario inventario = obtenerParaActualizar(idInventario);

        if (!Objects.equals(
                inventario.getSucursal().getId(),
                empleadoRegistrado.getSucursal().getId())) {
            throw new IllegalArgumentException(
                    "El empleado no pertenece a la sucursal del inventario."
            );
        }

        int stockAnterior = inventario.getExistencias();
        int stockNuevo;

        if ("AJUSTE_ENTRADA".equals(tipo)) {

            long resultado = (long) stockAnterior + cantidad;

            if (resultado > Integer.MAX_VALUE) {
                throw new IllegalArgumentException(
                        "Las existencias superan el máximo permitido."
                );
            }

            stockNuevo = (int) resultado;

        } else {

            if (cantidad > stockAnterior) {
                throw new IllegalArgumentException(
                        "No hay suficientes existencias para realizar "
                        + "el ajuste. Existencias actuales: " + stockAnterior
                );
            }

            stockNuevo = stockAnterior - cantidad;
        }

        inventario.setExistencias(stockNuevo);
        inventarioRepository.save(inventario);

        MovimientoInventario movimiento = new MovimientoInventario();

        movimiento.setInventario(inventario);
        movimiento.setEmpleado(empleadoRegistrado);
        movimiento.setTipo(tipo);
        movimiento.setCantidad(cantidad);
        movimiento.setStockAnterior(stockAnterior);
        movimiento.setStockNuevo(stockNuevo);
        movimiento.setFechaHora(LocalDateTime.now());
        movimiento.setObservacion(observacionLimpia);

        movimientoInventarioRepository.save(movimiento);
    }

    @Transactional
    public void actualizarStockMinimo(Integer id, Integer stockMinimo) {

        validarId(id);

        if (stockMinimo == null || stockMinimo < 0) {
            throw new IllegalArgumentException(
                    "El stock mínimo debe ser mayor o igual a cero."
            );
        }

        Inventario inventario = obtenerParaActualizar(id);

        inventario.setStockMinimo(stockMinimo);
        inventarioRepository.save(inventario);
    }

    private Inventario obtenerParaActualizar(Integer id) {

        Inventario inventario = inventarioRepository.findByIdAndSucursal_Empresa_Id(id, empresaContext.getEmpresaIdActual())
                .filter(i -> empresaContext.esSucursalGerenteActual(i.getSucursal().getId()))
                .orElseThrow(() -> new IllegalArgumentException(
                        "El inventario con ID " + id + " no existe."
                ));

        sucursalRepository.buscarParaActualizar(
                inventario.getSucursal().getId()
        ).orElseThrow(() -> new IllegalStateException(
                "La sucursal del inventario no existe."
        ));

        entityManager.refresh(
                inventario,
                LockModeType.PESSIMISTIC_WRITE
        );

        if (!Objects.equals(
                inventario.getSucursal().getEmpresa().getId(),
                inventario.getProducto().getEmpresa().getId())) {
            throw new IllegalStateException(
                    "El producto y la sucursal pertenecen a empresas distintas."
            );
        }

        if (inventario.getExistencias() == null
                || inventario.getExistencias() < 0) {
            throw new IllegalStateException(
                    "El inventario tiene existencias inválidas."
            );
        }

        return inventario;
    }
}
