package com.restauorder.repository;

import com.restauorder.domain.Pago;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PagoRepository extends JpaRepository<Pago, Integer> {

    public List<Pago> findByPedido_Id(Integer idPedido);

    public List<Pago> findByMetodoPago(String metodoPago);

    public List<Pago> findByPedido_Sucursal_Empresa_Id(Integer empresaId);

    public java.util.Optional<Pago> findByIdAndPedido_Sucursal_Empresa_Id(Integer id, Integer empresaId);
}