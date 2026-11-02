package com.restauorder.repository;

import com.restauorder.domain.DetallePedido;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DetallePedidoRepository extends JpaRepository<DetallePedido, Integer> {

    public List<DetallePedido> findByPedido_Id(Integer pedidoId);

    @EntityGraph(attributePaths = {"producto"})
    List<DetallePedido> findByPedido_IdIn(List<Integer> pedidosIds);

    public List<DetallePedido> findByProducto_Id(Integer productoId);

}