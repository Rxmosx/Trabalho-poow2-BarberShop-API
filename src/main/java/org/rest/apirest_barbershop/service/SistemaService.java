package org.rest.apirest_barbershop.service;

import lombok.RequiredArgsConstructor;
import org.rest.apirest_barbershop.dto.sistema.SistemaRequestDTO;
import org.rest.apirest_barbershop.dto.sistema.SistemaResponseDTO;
import org.rest.apirest_barbershop.exception.RecursoNaoEncontradoException;
import org.rest.apirest_barbershop.model.Sistema;
import org.rest.apirest_barbershop.repository.SistemaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SistemaService {

    private final SistemaRepository repository;

    @Transactional(readOnly = true)
    public SistemaResponseDTO buscarConfiguracoes() {
        return SistemaResponseDTO.fromEntity(carregar());
    }

    @Transactional
    public SistemaResponseDTO salvarNovasConfiguracoes(SistemaRequestDTO dto) {
        Sistema sistema = carregar();
        sistema.atualizar(dto.nomeEstudio(), dto.corPrincipal(), dto.tipografia(), dto.emailPublico(),
                dto.telefone(), dto.endereco(), dto.instagram());
        return SistemaResponseDTO.fromEntity(sistema);
    }

    private Sistema carregar() {
        return repository.findById(Sistema.ID_UNICO)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Configuração do sistema não encontrada."));
    }
}
