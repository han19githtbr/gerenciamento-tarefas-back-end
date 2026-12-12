package com.desafio.usuario.repository;

import com.desafio.usuario.model.Pessoa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PessoaRepository extends JpaRepository<Pessoa, Long> {

    @Query(nativeQuery = true, value = "SELECT * FROM pessoa ORDER BY id ASC")
    List<Pessoa> getAllPessoa();

    @Query("SELECT p FROM Pessoa p WHERE LOWER(p.nome) LIKE LOWER(CONCAT('%', :nome, '%'))")
    List<Pessoa> findByName(@Param("nome") String nome);

    @Query(nativeQuery = true, value = "SELECT * FROM pessoa as p WHERE p.nome = :nome")
    Pessoa checkNomePessoa(@Param("nome") String nome);

    @Query(nativeQuery = true, value = "SELECT * FROM pessoa ORDER BY ordem_apresentacao DESC")
    List<Pessoa> ordemApresentacaoDesc();

    Optional<Pessoa> findByEmail(String email);

    List<Pessoa> findByDepartamentoId(Long departamentoId);

    @Query("SELECT p.departamentoId, COUNT(p) FROM Pessoa p WHERE p.departamentoId IS NOT NULL GROUP BY p.departamentoId")
    List<Object[]> countGroupedByDepartamento();

    @Modifying
    @Query("UPDATE Pessoa p SET p.departamentoTitulo = :titulo WHERE p.departamentoId = :departamentoId")
    int updateDepartamentoTitulo(@Param("departamentoId") Long departamentoId, @Param("titulo") String titulo);
}
