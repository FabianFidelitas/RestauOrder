package com.restauorder.repository;

import com.restauorder.domain.Pedido;
import java.util.List;
import java.util.Collection;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PedidoRepository extends JpaRepository<Pedido, Integer> {

    public List<Pedido> findByEstado(String estado);

    List<Pedido> findBySucursal_IdAndEstadoInOrderByFechaHoraAsc(
            Integer sucursalId, Collection<String> estados);

    List<Pedido> findBySucursal_IdAndFechaHoraBetweenOrderByFechaHoraDesc(
            Integer sucursalId, LocalDateTime inicio, LocalDateTime fin);

    public List<Pedido> findByCliente_Id(Integer clienteId);

    public List<Pedido> findByCliente_IdOrderByFechaHoraDesc(Integer clienteId);

    public List<Pedido> findByCliente_IdAndSucursal_Empresa_IdOrderByFechaHoraDesc(
            Integer clienteId, Integer empresaId);

    public List<Pedido> findBySucursal_Id(Integer sucursalId);

    public List<Pedido> findBySucursal_IdAndSucursal_Empresa_Id(Integer sucursalId, Integer empresaId);

    public List<Pedido> findBySucursal_Empresa_Id(Integer empresaId);

    public List<Pedido> findBySucursal_Empresa_IdAndEstado(Integer empresaId, String estado);

    public java.util.Optional<Pedido> findByIdAndSucursal_Empresa_Id(Integer id, Integer empresaId);
}