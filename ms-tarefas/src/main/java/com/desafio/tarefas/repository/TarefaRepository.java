package com.desafio.tarefas.repository;

import com.desafio.tarefas.model.Tarefa;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface TarefaRepository extends JpaRepository<Tarefa, Long> {

    @Query("SELECT t FROM Tarefa t WHERE t.pessoaId IS NULL ORDER BY t.prazo ASC")
    List<Tarefa> findTarefasSemAlocacao(Pageable pageable);

    @Query(nativeQuery = true, value = "SELECT * FROM tarefa as t WHERE t.titulo = :titulo")
    Tarefa checkTituloTarefa(@Param("titulo") String titulo);

    boolean existsByTituloIgnoreCase(String titulo);

    @Query(nativeQuery = true, value = "SELECT * FROM tarefa ORDER BY ordem_apresentacao DESC")
    List<Tarefa> ordemApresentacaoDesc();

    @Query("SELECT DISTINCT t FROM Tarefa t LEFT JOIN FETCH t.alocacoes a ORDER BY t.id ASC")
    List<Tarefa> getAllTarefa();

    @Query("SELECT t FROM Tarefa t WHERE t.pessoaId IS NOT NULL AND t.finalizado = false AND t.emAndamento = true")
    List<Tarefa> findTarefasEmAndamento();

    @Query("SELECT COUNT(t) FROM Tarefa t WHERE t.pessoaId IS NOT NULL AND t.finalizado = false AND t.emAndamento = true")
    long countTarefasEmAndamento();

    @Query("SELECT COUNT(DISTINCT t) FROM Tarefa t LEFT JOIN t.alocacoes a WHERE t.finalizado = false AND t.pessoaId IS NULL AND a IS NULL")
    long countPendentes();

    @Query("SELECT COUNT(t) FROM Tarefa t WHERE t.finalizado = true")
    long countConcluidas();

    @Query("SELECT DISTINCT t FROM Tarefa t LEFT JOIN FETCH t.alocacoes a WHERE t.pessoaId = :pessoaId OR a.pessoaId = :pessoaId ORDER BY t.prazo ASC")
    List<Tarefa> findByPessoaId(@Param("pessoaId") Long pessoaId);

    @Query("SELECT DISTINCT t FROM Tarefa t LEFT JOIN FETCH t.alocacoes a WHERE t.prazo = :amanha AND t.finalizado = false AND (t.lembreteD1Prazo IS NULL OR t.lembreteD1Prazo <> t.prazo) AND (t.pessoaId IS NOT NULL OR a IS NOT NULL)")
    List<Tarefa> findTarefasParaLembrete(@Param("amanha") LocalDate amanha);

    @Query("SELECT COUNT(t) FROM Tarefa t WHERE t.prazo < :hoje AND t.finalizado = false")
    long countVencidas(@Param("hoje") LocalDate hoje);

    @Query("SELECT DISTINCT t FROM Tarefa t LEFT JOIN FETCH t.alocacoes a WHERE t.prazo < :hoje AND t.finalizado = false")
    List<Tarefa> findVencidas(@Param("hoje") LocalDate hoje);

    @Query("SELECT t.departamentoId, COUNT(t) FROM Tarefa t WHERE t.departamentoId IS NOT NULL GROUP BY t.departamentoId")
    List<Object[]> countGroupedByDepartamento();

    @Query("SELECT t FROM Tarefa t WHERE t.pessoaId IN :pessoaIds AND t.dataCriacao = :dataCriacao")
    List<Tarefa> findByPessoaIdInAndDataCriacao(@Param("pessoaIds") List<Long> pessoaIds,
                                                @Param("dataCriacao") LocalDateTime dataCriacao);

    @Modifying
    @Query("UPDATE Tarefa t SET t.pessoaNome = :nome, t.pessoaEmail = :email WHERE t.pessoaId = :pessoaId")
    int updatePessoaInfo(@Param("pessoaId") Long pessoaId, @Param("nome") String nome, @Param("email") String email);

    @Modifying
    @Query("UPDATE Tarefa t SET t.departamentoTitulo = :titulo WHERE t.departamentoId = :departamentoId")
    int updateDepartamentoTitulo(@Param("departamentoId") Long departamentoId, @Param("titulo") String titulo);
}
