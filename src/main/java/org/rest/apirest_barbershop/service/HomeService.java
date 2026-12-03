package org.rest.apirest_barbershop.service;

import lombok.RequiredArgsConstructor;
import org.rest.apirest_barbershop.dto.home.HomeResponseDTO;
import org.rest.apirest_barbershop.model.Usuario;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Agrega, numa chamada so, os dados que a tela inicial precisa. */
@Service
@RequiredArgsConstructor
public class HomeService {

    private final SistemaService sistemaService;
    private final ServicoService servicoService;
    private final FuncionarioService funcionarioService;
    private final AgendamentoService agendamentoService;

    @Transactional(readOnly = true)
    public HomeResponseDTO obterDadosHome(Usuario usuario) {
        return new HomeResponseDTO(
                sistemaService.buscarConfiguracoes(),
                agendamentoService.listarDoCliente(usuario),
                servicoService.listar(),
                funcionarioService.listar()
        );
    }
}
