package com.restauorder.repository;

import com.restauorder.domain.Factura;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface FacturaRepository extends JpaRepository<Factura, Integer> {

    public Optional<Factura> findByPedido_Id(Integer idPedido);

    public Optional<Factura> findByNumeroFactura(String numeroFactura);

    public List<Factura> findByEstado(String estado);

    boolean existsByPedido_Id(Integer idPedido);

    boolean existsByNumeroFactura(String numeroFactura);
}