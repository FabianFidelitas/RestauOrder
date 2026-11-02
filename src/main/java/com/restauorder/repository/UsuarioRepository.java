package com.restauorder.repository;

import com.restauorder.domain.Usuario;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    public List<Usuario> findByActivoTrue();

    public Optional<Usuario> findByCorreo(String correo);

    public boolean existsByCorreo(String correo);

    public boolean existsByCorreoAndIdNot(String correo, Integer id);
}