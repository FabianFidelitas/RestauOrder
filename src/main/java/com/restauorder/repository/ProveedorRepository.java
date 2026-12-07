package com.restauorder.repository;

import com.restauorder.domain.Proveedor;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProveedorRepository extends JpaRepository<Proveedor, Integer> {

    public List<Proveedor> findByActivoTrue();

    public List<Proveedor> findByEmpresa_Id(Integer empresaId);

    public List<Proveedor> findByEmpresa_IdAndActivoTrue(Integer empresaId);

    public java.util.Optional<Proveedor> findByIdAndEmpresa_Id(Integer id, Integer empresaId);
}