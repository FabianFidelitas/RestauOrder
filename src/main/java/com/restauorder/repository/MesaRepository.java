package com.restauorder.repository;

import com.restauorder.domain.Mesa;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MesaRepository extends JpaRepository<Mesa, Integer> {

    List<Mesa> findBySucursal_Id(Integer idSucursal);

    List<Mesa> findBySucursal_IdAndEstado(Integer idSucursal, String estado);

    List<Mesa> findByEstado(String estado);

    List<Mesa> findBySucursal_Empresa_Id(Integer empresaId);

    java.util.Optional<Mesa> findByIdAndSucursal_Empresa_Id(Integer id, Integer empresaId);

    boolean existsBySucursal_IdAndNumero(Integer idSucursal, Integer numero);

    boolean existsBySucursal_IdAndNumeroAndIdNot(Integer idSucursal,Integer numero,Integer id);
}