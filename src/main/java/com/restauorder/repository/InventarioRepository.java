package com.restauorder.repository;

import com.restauorder.domain.Inventario;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface InventarioRepository extends JpaRepository<Inventario, Integer> {

    public Optional<Inventario> findBySucursal_IdAndProducto_Id(Integer sucursalId,Integer productoId);

    public List<Inventario> findBySucursal_Id(Integer sucursalId);

    public List<Inventario> findByProducto_Id(Integer productoId);

    @Query("SELECT i FROM Inventario i "
            + "WHERE i.existencias <= i.stockMinimo")
    public List<Inventario> findInventarioBajoMinimo();

    @Query("SELECT i FROM Inventario i "
            + "WHERE i.sucursal.id = :sucursalId "
            + "AND i.existencias <= i.stockMinimo")
    public List<Inventario> findInventarioBajoMinimoPorSucursal(
            @Param("sucursalId") Integer sucursalId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Inventario i "
            + "WHERE i.sucursal.id = :sucursalId "
            + "AND i.producto.id = :productoId")
    public Optional<Inventario> buscarParaActualizar(
            @Param("sucursalId") Integer sucursalId,
            @Param("productoId") Integer productoId
    );
}