package com.restauorder.repository;

import com.restauorder.domain.Empleado;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EmpleadoRepository extends JpaRepository<Empleado, Integer> {

    public List<Empleado> findByActivoTrue();

    public List<Empleado> findBySucursal_Id(Integer sucursalId);

    public List<Empleado> findBySucursal_IdAndActivoTrue(Integer sucursalId);

    public List<Empleado> findByRol(String rol);

    public List<Empleado> findBySucursal_IdAndRol(
            Integer sucursalId, String rol
    );
}