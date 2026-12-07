package com.restauorder.repository;

import com.restauorder.domain.Cliente;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ClienteRepository extends JpaRepository<Cliente, Integer> {

    public List<Cliente> findByEmpresa_Id(Integer empresaId);

    public java.util.Optional<Cliente> findByIdAndEmpresa_Id(Integer id, Integer empresaId);

    public boolean existsByIdentificacion(String identificacion);

    public boolean existsByIdentificacionAndIdNot(
            String identificacion, Integer id
    );

    public boolean existsByCorreo(String correo);
}