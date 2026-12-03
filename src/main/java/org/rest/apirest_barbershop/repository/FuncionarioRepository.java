package org.rest.apirest_barbershop.repository;

import org.rest.apirest_barbershop.dto.funcionario.FuncionarioResponseDTO;
import org.rest.apirest_barbershop.model.Funcionario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FuncionarioRepository extends JpaRepository<Funcionario, Long> {

    @Query("""
            SELECT new org.rest.apirest_barbershop.dto.funcionario.FuncionarioResponseDTO(
                       f.idFuncionario, f.nome, f.descricao, f.ativo, COUNT(a))
            FROM Funcionario f LEFT JOIN Agendamento a ON a.profissional = f
            GROUP BY f.idFuncionario, f.nome, f.descricao, f.ativo
            ORDER BY f.idFuncionario
            """)
    List<FuncionarioResponseDTO> listarComTotalDeAgendamentos();

    @Query("""
            SELECT new org.rest.apirest_barbershop.dto.funcionario.FuncionarioResponseDTO(
                       f.idFuncionario, f.nome, f.descricao, f.ativo, COUNT(a))
            FROM Funcionario f LEFT JOIN Agendamento a ON a.profissional = f
            WHERE f.idFuncionario = :id
            GROUP BY f.idFuncionario, f.nome, f.descricao, f.ativo
            """)
    Optional<FuncionarioResponseDTO> buscarComTotalDeAgendamentos(@Param("id") Long id);
}
