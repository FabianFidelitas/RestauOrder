package com.restauorder.service;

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

    @PersistenceContext
    private EntityManager entityManager;

    // Obtener todos los inventarios.
    @Transactional(readOnly = true)
    public List<Inventario> getInventarios() {
        return inventarioRepository.findAll();
    }

    // Obtener un inventario por ID.
    @Transactional(readOnly = true)
    public Optional<Inventario> getInventario(Integer id) {
        validarId(id);
        return inventarioRepository.findById(id);
    }

    // Obtener inventarios de una sucursal.
    @Transactional(readOnly = true)
    public List<Inventario> getInventarioPorSucursal(Integer sucursalId) {
        validarId(sucursalId);
        return inventarioRepository.findBySucursal_Id(sucursalId);
    }

    // Obtener inventarios de un producto.
    @Transactional(readOnly = true)
    public List<Inventario> getInventarioPorProducto(Integer productoId) {
        validarId(productoId);
        return inventarioRepository.findByProducto_Id(productoId);
    }

    // Obtener inventarios en el mínimo o por debajo de él.
    @Transactional(readOnly = true)
    public List<Inventario> getInventarioBajoMinimo() {
        return inventarioRepository.findInventarioBajoMinimo();
    }

    // Obtener inventarios bajos de una sucursal.
    @Transactional(readOnly = true)
    public List<Inventario> getInventarioBajoMinimoPorSucursal(
            Integer sucursalId) {

        validarId(sucursalId);

        return inventarioRepository
                .findInventarioBajoMinimoPorSucursal(sucursalId);
    }

    // Registrar una entrada o salida manual de inventario.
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

        // Recuperar el empleado desde la base de datos.
        Empleado empleadoRegistrado = empleadoRepository
                .findById(empleado.getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "El empleado seleccionado no existe."
                ));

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

        // Obtener y bloquear las existencias actuales.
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

            // Evitar que la suma supere el máximo de un INT.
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

        // Guardar el movimiento en la misma transacción.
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

    // Modificar el stock mínimo sin cambiar las existencias.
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

    // Este método se utiliza dentro de las transacciones anteriores.
    private Inventario obtenerParaActualizar(Integer id) {

        Inventario inventario = inventarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El inventario con ID " + id + " no existe."
                ));

        // Mantener el mismo orden de bloqueo que CompraService:
        // primero la sucursal y después el inventario.
        sucursalRepository.buscarParaActualizar(
                inventario.getSucursal().getId()
        ).orElseThrow(() -> new IllegalStateException(
                "La sucursal del inventario no existe."
        ));

        // Recargar las existencias después de esperar el bloqueo.
        // Así no se trabaja con una cantidad leída anteriormente.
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

    // Validar identificadores.
    private void validarId(Integer id) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "Debe indicar un ID válido."
            );
        }
    }

    // Quitar espacios externos y convertir textos vacíos en null.
    private String limpiarTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            return null;
        }

        return texto.trim();
    }
}