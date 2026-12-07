package com.restauorder.repository;

import com.restauorder.domain.Compra;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface CompraRepository extends JpaRepository<Compra, Integer> {

    public List<Compra> findBySucursal_Id(Integer sucursalId);

    public List<Compra> findBySucursal_IdAndSucursal_Empresa_Id(Integer sucursalId, Integer empresaId);

    public List<Compra> findByProveedor_Id(Integer proveedorId);

    public List<Compra> findByEstado(String estado);

    public List<Compra> findBySucursal_Empresa_Id(Integer empresaId);

    public List<Compra> findBySucursal_Empresa_IdAndEstado(Integer empresaId, String estado);

    public java.util.Optional<Compra> findByIdAndSucursal_Empresa_Id(Integer id, Integer empresaId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Compra c WHERE c.id = :id")
    public Optional<Compra> buscarParaActualizar(
            @Param("id") Integer id
    );
}