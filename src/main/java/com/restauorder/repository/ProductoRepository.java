package com.restauorder.repository;

import com.restauorder.domain.Producto;
import java.util.List;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductoRepository extends JpaRepository<Producto, Integer> {

    public List<Producto> findByActivoTrue();

    public List<Producto> findByEmpresa_Id(Integer empresaId);

    public List<Producto> findByEmpresa_IdAndActivoTrue(Integer empresaId);

    public java.util.Optional<Producto> findByIdAndEmpresa_Id(Integer id, Integer empresaId);

    public List<Producto> findByCategoria_Id(Integer categoriaId);

    public List<Producto> findByCategoria_IdAndActivoTrue(Integer categoriaId);

    @Modifying
    @Query(value =
            "UPDATE producto SET imagen = :foto WHERE id = :id AND empresa_id = :empresa", nativeQuery = true)
    void guardarImagen(@Param("id") Integer id,
            @Param("empresa") Integer empresa,
            @Param("foto") byte[] foto);
}