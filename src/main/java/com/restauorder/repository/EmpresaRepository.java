package com.restauorder.repository;

import com.restauorder.domain.Empresa;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface EmpresaRepository extends JpaRepository<Empresa, Integer> {

    public List<Empresa> findByActivaTrue();

    public java.util.Optional<Empresa> findByIdAndActivaTrue(Integer id);

}