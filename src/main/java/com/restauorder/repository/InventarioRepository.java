package com.restauorder.repository;

import com.restauorder.domain.Inventario;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface InventarioRepository extends JpaRepository<Inventario, Integer> {

    interface StockProducto {
        Integer getProductoId();
        Integer getDisponibles();
    }

    @Query(value = """
            SELECT i.producto_id AS productoId,
                   GREATEST(0, i.existencias - COALESCE(r.cantidad, 0)) AS disponibles
            FROM inventario i
            LEFT JOIN (
                SELECT d.producto_id, SUM(d.cantidad) AS cantidad
                FROM pedido p JOIN detalle_pedido d ON d.pedido_id = p.id
                WHERE p.sucursal_id = :sucursal AND p.estado = 'PENDIENTE'
                  AND p.inventario_descontado = 0 AND p.fecha_hora > :desde
                  AND p.id <> :excluir
                GROUP BY d.producto_id
            ) r ON r.producto_id = i.producto_id
            WHERE i.sucursal_id = :sucursal
            """, nativeQuery = true)
    List<StockProducto> consultarDisponibilidad(@Param("sucursal") Integer sucursal,
            @Param("desde") LocalDateTime desde, @Param("excluir") int excluir);

    default Map<Integer, Integer> disponiblesParaPedido(Integer sucursalId, int excluirPedidoId) {
        var resultado = new HashMap<Integer, Integer>();
        for (var fila : consultarDisponibilidad(sucursalId, LocalDateTime.now().minusMinutes(5), excluirPedidoId)) {
            resultado.put(fila.getProductoId(), fila.getDisponibles());
        }
        return resultado;
    }

    public Optional<Inventario> findBySucursal_IdAndProducto_Id(Integer sucursalId,Integer productoId);

    public List<Inventario> findBySucursal_Id(Integer sucursalId);

    public List<Inventario> findBySucursal_IdAndSucursal_Empresa_Id(Integer sucursalId, Integer empresaId);

    public List<Inventario> findBySucursal_Empresa_Id(Integer empresaId);

    public java.util.Optional<Inventario> findByIdAndSucursal_Empresa_Id(Integer id, Integer empresaId);

    public List<Inventario> findByProducto_Id(Integer productoId);

    @Query("SELECT i FROM Inventario i "
            + "WHERE i.existencias <= i.stockMinimo")
    public List<Inventario> findInventarioBajoMinimo();

    @Query("SELECT i FROM Inventario i WHERE i.sucursal.empresa.id = :empresaId AND i.existencias <= i.stockMinimo")
    public List<Inventario> findInventarioBajoMinimoPorEmpresa(@Param("empresaId") Integer empresaId);

    @Query("SELECT i FROM Inventario i "
            + "WHERE i.sucursal.id = :sucursalId "
            + "AND i.existencias <= i.stockMinimo")
    public List<Inventario> findInventarioBajoMinimoPorSucursal(
            @Param("sucursalId") Integer sucursalId
    );

    @Query("SELECT i FROM Inventario i WHERE i.sucursal.id = :sucursalId "
            + "AND i.sucursal.empresa.id = :empresaId AND i.existencias <= i.stockMinimo")
    public List<Inventario> findInventarioBajoMinimoPorSucursalYEmpresa(
            @Param("sucursalId") Integer sucursalId,
            @Param("empresaId") Integer empresaId
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Inventario i "
            + "WHERE i.sucursal.id = :sucursalId "
            + "AND i.producto.id = :productoId")
    public Optional<Inventario> buscarParaActualizar(
            @Param("sucursalId") Integer sucursalId,
            @Param("productoId") Integer productoId
    );
}