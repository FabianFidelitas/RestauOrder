package com.restauorder.service;

import com.restauorder.domain.MovimientoInventario;
import com.restauorder.repository.MovimientoInventarioRepository;
import com.restauorder.repository.SucursalRepository;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MovimientoInventarioService {

    private final MovimientoInventarioRepository movimientoInventarioRepository;
    private final SucursalRepository sucursalRepository;
    private final EmpresaService empresaContext;

    // Obtener todos los movimientos
    @Transactional(readOnly = true)
    public List<MovimientoInventario> getMovimientos() {
        if (empresaContext.esGerente()) {
            return movimientoInventarioRepository.findByInventario_Sucursal_Id(empresaContext.getSucursalGerenteActualId());
        }
        return movimientoInventarioRepository.findByInventario_Sucursal_Empresa_Id(empresaContext.getEmpresaIdActual());
    }

    // Obtener un movimiento por su ID
    @Transactional(readOnly = true)
    public MovimientoInventario getMovimiento(Integer id) {
        return movimientoInventarioRepository.findByIdAndInventario_Sucursal_Empresa_Id(
                        id, empresaContext.getEmpresaIdActual())
                .filter(m -> empresaContext.esSucursalGerenteActual(m.getInventario().getSucursal().getId()))
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró el movimiento con ID: " + id
                ));
    }

    // Obtener movimientos de un producto
    @Transactional(readOnly = true)
    public List<MovimientoInventario> getMovimientosPorProducto(Integer idProducto) {
        return getMovimientos().stream()
                .filter(m -> m.getInventario().getProducto() != null && idProducto.equals(m.getInventario().getProducto().getId())).toList();
    }

    // Obtener movimientos de una sucursal
    @Transactional(readOnly = true)
    public List<MovimientoInventario> getMovimientosPorSucursal(Integer idSucursal) {
        empresaContext.validarSucursalGerente(idSucursal);
        sucursalRepository.findByIdAndEmpresa_Id(idSucursal, empresaContext.getEmpresaIdActual())
                .orElseThrow(() -> new IllegalArgumentException(
                        "La sucursal no pertenece a la empresa activa."));
        return movimientoInventarioRepository.findByInventario_Sucursal_IdAndInventario_Sucursal_Empresa_Id(
                idSucursal, empresaContext.getEmpresaIdActual());
    }

    // Obtener movimientos de una empresa
    @Transactional(readOnly = true)
    public List<MovimientoInventario> getMovimientosPorEmpresa(Integer idEmpresa) {
        empresaContext.validarEmpresa(idEmpresa);
        if (empresaContext.esGerente()) {
            return getMovimientos();
        }
        return movimientoInventarioRepository.findByInventario_Sucursal_Empresa_Id(idEmpresa);
    }

    // Obtener movimientos por tipo
    @Transactional(readOnly = true)
    public List<MovimientoInventario> getMovimientosPorTipo(String tipo) {
        return getMovimientos().stream().filter(m -> tipo.equals(m.getTipo())).toList();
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
        return getMovimientos().stream()
                .filter(m -> m.getFechaHora() != null && !m.getFechaHora().isBefore(fechaInicio) && !m.getFechaHora().isAfter(fechaFin)).toList();
    }
}