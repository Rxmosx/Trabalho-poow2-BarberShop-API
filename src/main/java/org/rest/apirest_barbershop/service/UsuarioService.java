package org.rest.apirest_barbershop.service;

import lombok.RequiredArgsConstructor;
import org.rest.apirest_barbershop.dto.usuario.UsuarioCadastroRequestDTO;
import org.rest.apirest_barbershop.dto.usuario.UsuarioResponseDTO;
import org.rest.apirest_barbershop.exception.AcessoNegadoException;
import org.rest.apirest_barbershop.exception.ConflitoException;
import org.rest.apirest_barbershop.exception.RecursoNaoEncontradoException;
import org.rest.apirest_barbershop.model.Role;
import org.rest.apirest_barbershop.model.StatusAgendamento;
import org.rest.apirest_barbershop.model.Usuario;
import org.rest.apirest_barbershop.repository.UsuarioRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private static final String MSG_EMAIL_DUPLICADO = "Já existe um usuário cadastrado com este e-mail.";

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UsuarioResponseDTO criar(UsuarioCadastroRequestDTO dto) {
        if (repository.existsByEmail(dto.email())) {
            throw new ConflitoException(MSG_EMAIL_DUPLICADO);
        }

        Usuario usuario = new Usuario(dto.nome(), dto.email(), passwordEncoder.encode(dto.senha()), Role.CLIENTE);
        try {
            return UsuarioResponseDTO.fromEntity(repository.saveAndFlush(usuario));
        } catch (DataIntegrityViolationException e) {
            // duas requisicoes simultaneas passaram pelo existsByEmail; a constraint unique decide
            throw new ConflitoException(MSG_EMAIL_DUPLICADO);
        }
    }

    /** Um cliente so enxerga o proprio cadastro; o ADMIN enxerga qualquer um. */
    @Transactional(readOnly = true)
    public UsuarioResponseDTO buscarPorUuid(UUID uuid, Usuario solicitante) {
        if (!solicitante.isAdmin() && !solicitante.getUuid().equals(uuid)) {
            throw new AcessoNegadoException("Você só pode consultar o seu próprio cadastro.");
        }
        return repository.findByUuid(uuid)
                .map(UsuarioResponseDTO::fromEntity)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponseDTO> listarClientes() {
        return repository.listarComTotalDeAtendimentos(Role.CLIENTE, StatusAgendamento.CONCLUIDO);
    }
}
