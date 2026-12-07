package com.restauorder.repository;

import com.restauorder.domain.Sucursal;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface SucursalRepository extends JpaRepository<Sucursal, Integer> {

    public List<Sucursal> findByActivaTrue();

    public List<Sucursal> findByEmpresa_Id(Integer empresaId);

    public List<Sucursal> findByEmpresa_IdAndActivaTrue(Integer empresaId);

    public Optional<Sucursal> findByIdAndEmpresa_Id(Integer id, Integer empresaId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Sucursal s WHERE s.id = :id AND s.empresa.id = :empresaId")
    public Optional<Sucursal> buscarParaActualizarPorEmpresa(
            @Param("id") Integer id,
            @Param("empresaId") Integer empresaId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Sucursal s WHERE s.id = :id")
    public Optional<Sucursal> buscarParaActualizar(
            @Param("id") Integer id
    );
}