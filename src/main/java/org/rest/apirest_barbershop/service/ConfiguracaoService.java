package org.rest.apirest_barbershop.service;

import lombok.RequiredArgsConstructor;
import org.rest.apirest_barbershop.dto.configuracao.ConfiguracaoRequestDTO;
import org.rest.apirest_barbershop.dto.configuracao.ConfiguracaoResponseDTO;
import org.rest.apirest_barbershop.exception.RecursoNaoEncontradoException;
import org.rest.apirest_barbershop.model.Configuracao;
import org.rest.apirest_barbershop.repository.ConfiguracaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ConfiguracaoService {

    private final ConfiguracaoRepository repository;

    @Transactional(readOnly = true)
    public ConfiguracaoResponseDTO buscarConfiguracoes() {
        return ConfiguracaoResponseDTO.fromEntity(carregar());
    }

    @Transactional
    public ConfiguracaoResponseDTO atualizarConfiguracoes(ConfiguracaoRequestDTO dto) {
        Configuracao configuracao = carregar();
        configuracao.atualizar(dto.nomeEstudio(), dto.corPrincipal(), dto.tipografia(), dto.emailPublico(),
                dto.telefone(), dto.endereco(), dto.instagram());
        return ConfiguracaoResponseDTO.fromEntity(configuracao);
    }

    private Configuracao carregar() {
        return repository.findById(Configuracao.ID_UNICO)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Configuração da barbearia não encontrada."));
    }
}
