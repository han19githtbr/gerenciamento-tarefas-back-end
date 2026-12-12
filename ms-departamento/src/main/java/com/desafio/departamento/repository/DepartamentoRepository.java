package com.desafio.departamento.repository;

import com.desafio.departamento.model.Departamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DepartamentoRepository extends JpaRepository<Departamento, Long> {

    @Query(nativeQuery = true, value = "SELECT * FROM departamento as d WHERE d.titulo = :titulo")
    Departamento checkTituloDepartamento(@Param("titulo") String titulo);

    @Query(nativeQuery = true, value = "SELECT * FROM departamento ORDER BY id ASC")
    List<Departamento> getAllDepartamento();

    @Query(nativeQuery = true, value = "SELECT * FROM departamento ORDER BY ordem_apresentacao DESC")
    List<Departamento> ordemApresentacaoDesc();

    @Query(nativeQuery = true, value = "SELECT * FROM departamento ORDER BY ordem_apresentacao ASC")
    List<Departamento> ordemApresentacaoAsc();
}
