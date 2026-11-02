package com.restauorder.repository;

import com.restauorder.domain.DetalleCompra;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DetalleCompraRepository extends JpaRepository<DetalleCompra, Integer> {

    public List<DetalleCompra> findByCompra_Id(Integer idCompra);

    public List<DetalleCompra> findByProducto_Id(Integer idProducto);

}