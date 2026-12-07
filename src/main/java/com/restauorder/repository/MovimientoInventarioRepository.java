package com.restauorder.repository;

import com.restauorder.domain.MovimientoInventario;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MovimientoInventarioRepository extends JpaRepository<MovimientoInventario, Integer> {

    public List<MovimientoInventario> findByInventario_Producto_Id(Integer idProducto);

    public List<MovimientoInventario> findByInventario_Sucursal_Id(Integer idSucursal);

    public List<MovimientoInventario> findByInventario_Sucursal_IdAndInventario_Sucursal_Empresa_Id(
            Integer idSucursal, Integer empresaId);

    public List<MovimientoInventario> findByInventario_Sucursal_Empresa_Id(Integer idEmpresa);

    public java.util.Optional<MovimientoInventario> findByIdAndInventario_Sucursal_Empresa_Id(
            Integer id, Integer idEmpresa);

    public List<MovimientoInventario> findByTipo(String tipo);

    public List<MovimientoInventario> findByFechaHoraBetween(LocalDateTime fechaInicio,LocalDateTime fechaFin
    );
}