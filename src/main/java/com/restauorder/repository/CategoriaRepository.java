package com.restauorder.repository;

import com.restauorder.domain.Categoria;
import java.util.List;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CategoriaRepository extends JpaRepository<Categoria, Integer> {

    public List<Categoria> findByEmpresa_Id(Integer empresaId);

    public java.util.Optional<Categoria> findByIdAndEmpresa_Id(Integer id, Integer empresaId);

    public boolean existsByEmpresa_IdAndNombre(
            Integer empresaId, String nombre
    );

    public boolean existsByEmpresa_IdAndNombreAndIdNot(
            Integer empresaId, String nombre, Integer id
    );

    @Modifying
    @Query(value =
            "UPDATE categoria SET imagen = :foto WHERE id = :id AND empresa_id = :empresa", nativeQuery = true)
    void guardarImagen(@Param("id") Integer id,
            @Param("empresa") Integer empresa,
            @Param("foto") byte[] foto);
}