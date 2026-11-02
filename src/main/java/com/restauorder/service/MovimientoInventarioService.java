package com.restauorder.service;

import com.restauorder.domain.MovimientoInventario;
import com.restauorder.repository.MovimientoInventarioRepository;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MovimientoInventarioService {

    private final MovimientoInventarioRepository movimientoInventarioRepository;

    // Obtener todos los movimientos
    @Transactional(readOnly = true)
    public List<MovimientoInventario> getMovimientos() {
        return movimientoInventarioRepository.findAll();
    }

    // Obtener un movimiento por su ID
    @Transactional(readOnly = true)
    public MovimientoInventario getMovimiento(Integer id) {
        return movimientoInventarioRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró el movimiento con ID: " + id
                ));
    }

    // Obtener movimientos de un producto
    @Transactional(readOnly = true)
    public List<MovimientoInventario> getMovimientosPorProducto(Integer idProducto) {
        return movimientoInventarioRepository.findByInventario_Producto_Id(idProducto);
    }

    // Obtener movimientos de una sucursal
    @Transactional(readOnly = true)
    public List<MovimientoInventario> getMovimientosPorSucursal(Integer idSucursal) {
        return movimientoInventarioRepository.findByInventario_Sucursal_Id(idSucursal);
    }

    // Obtener movimientos de una empresa
    @Transactional(readOnly = true)
    public List<MovimientoInventario> getMovimientosPorEmpresa(Integer idEmpresa) {
        return movimientoInventarioRepository.findByInventario_Sucursal_Empresa_Id(idEmpresa);
    }

    // Obtener movimientos por tipo
    @Transactional(readOnly = true)
    public List<MovimientoInventario> getMovimientosPorTipo(String tipo) {
        return movimientoInventarioRepository.findByTipo(tipo);
    }

    // Obtener movimientos entre dos fechas
    @Transactional(readOnly = true)
    public List<MovimientoInventario> getMovimientosPorFecha(LocalDateTime fechaInicio,LocalDateTime fechaFin) {
        if (fechaInicio == null || fechaFin == null) {
            throw new IllegalArgumentException("Debe indicar ambas fechas.");
        }
        if (fechaInicio.isAfter(fechaFin)) {
            throw new IllegalArgumentException(
                    "La fecha inicial no puede ser posterior a la fecha final."
            );
        }
        return movimientoInventarioRepository.findByFechaHoraBetween(
                fechaInicio, fechaFin
        );
    }
}