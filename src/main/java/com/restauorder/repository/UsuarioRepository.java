package com.restauorder.repository;

import com.restauorder.domain.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    public List<Usuario> findByActivoTrue();

    public Optional<Usuario> findByCorreo(String correo);

    @EntityGraph(attributePaths = {"empleado.sucursal.empresa", "cliente.empresa", "rol.permisos"})
    Optional<Usuario> findOneByCorreo(String correo);

    @EntityGraph(attributePaths = {"empleado.sucursal.empresa", "cliente.empresa", "rol.permisos"})
    @Query("SELECT u FROM Usuario u LEFT JOIN u.empleado e LEFT JOIN e.sucursal s LEFT JOIN u.cliente c "
            + "WHERE s.empresa.id = :empresaId OR c.empresa.id = :empresaId")
    List<Usuario> findByEmpresaId(@Param("empresaId") Integer empresaId);

    @EntityGraph(attributePaths = {"empleado.sucursal.empresa", "cliente.empresa", "rol.permisos"})
    @Query("SELECT u FROM Usuario u LEFT JOIN u.empleado e LEFT JOIN e.sucursal s LEFT JOIN u.cliente c "
            + "WHERE (s.empresa.id = :empresaId OR c.empresa.id = :empresaId) AND u.activo = true")
    List<Usuario> findActivosByEmpresaId(@Param("empresaId") Integer empresaId);

    @EntityGraph(attributePaths = {"empleado.sucursal.empresa", "cliente.empresa", "rol.permisos"})
    @Query("SELECT u FROM Usuario u LEFT JOIN u.empleado e LEFT JOIN e.sucursal s LEFT JOIN u.cliente c "
            + "WHERE u.id = :id AND (s.empresa.id = :empresaId OR c.empresa.id = :empresaId)")
    Optional<Usuario> findByIdAndEmpresaId(@Param("id") Integer id, @Param("empresaId") Integer empresaId);

    public boolean existsByCorreo(String correo);

    public boolean existsByCorreoAndIdNot(String correo, Integer id);
}
