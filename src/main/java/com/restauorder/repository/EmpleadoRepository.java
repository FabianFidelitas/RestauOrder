package com.restauorder.repository;

import com.restauorder.domain.Empleado;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EmpleadoRepository extends JpaRepository<Empleado, Integer> {

    public List<Empleado> findByActivoTrue();

    public List<Empleado> findBySucursal_Id(Integer sucursalId);

    public List<Empleado> findBySucursal_IdAndSucursal_Empresa_Id(Integer sucursalId, Integer empresaId);

    public List<Empleado> findBySucursal_IdAndSucursal_Empresa_IdAndActivoTrue(Integer sucursalId, Integer empresaId);

    public List<Empleado> findBySucursal_IdAndRolAndSucursal_Empresa_Id(Integer sucursalId, String rol, Integer empresaId);

    public List<Empleado> findBySucursal_IdAndActivoTrue(Integer sucursalId);

    public List<Empleado> findBySucursal_Empresa_Id(Integer empresaId);

    public List<Empleado> findBySucursal_Empresa_IdAndActivoTrue(Integer empresaId);

    public List<Empleado> findBySucursal_Empresa_IdAndRol(Integer empresaId, String rol);

    public java.util.Optional<Empleado> findByIdAndSucursal_Empresa_Id(Integer id, Integer empresaId);

    public List<Empleado> findByRol(String rol);

    public List<Empleado> findBySucursal_IdAndRol(
            Integer sucursalId, String rol
    );
}