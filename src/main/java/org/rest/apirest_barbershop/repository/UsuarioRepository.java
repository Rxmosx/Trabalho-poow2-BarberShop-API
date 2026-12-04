package org.rest.apirest_barbershop.repository;

import org.rest.apirest_barbershop.exception.RecursoNaoEncontradoException;
import org.rest.apirest_barbershop.dto.usuario.UsuarioResponseDTO;
import org.rest.apirest_barbershop.model.Role;
import org.rest.apirest_barbershop.model.StatusAgendamento;
import org.rest.apirest_barbershop.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    Optional<Usuario> findByUuid(UUID uuid);

    boolean existsByEmail(String email);

    default Usuario buscarPorUuid(UUID uuid) {
        return findByUuid(uuid)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
    }

    @Query("""
            SELECT new org.rest.apirest_barbershop.dto.usuario.UsuarioResponseDTO(
                       u.uuid, u.nome, u.email, u.ativo, COUNT(a))
            FROM Usuario u LEFT JOIN Agendamento a ON a.cliente = u AND a.status = :statusContado
            WHERE u.role = :role
            GROUP BY u.idUsuario, u.uuid, u.nome, u.email, u.ativo
            ORDER BY u.nome
            """)
    List<UsuarioResponseDTO> listarComTotalDeAtendimentos(@Param("role") Role role,
                                                          @Param("statusContado") StatusAgendamento statusContado);
}
