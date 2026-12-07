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

    public Optional<Factura> findByNumeroFacturaAndPedido_Sucursal_Empresa_Id(
            String numeroFactura, Integer empresaId);

    public List<Factura> findByEstado(String estado);

    public List<Factura> findByPedido_Sucursal_Empresa_Id(Integer empresaId);

    public java.util.Optional<Factura> findByIdAndPedido_Sucursal_Empresa_Id(Integer id, Integer empresaId);

    boolean existsByPedido_Id(Integer idPedido);
}
