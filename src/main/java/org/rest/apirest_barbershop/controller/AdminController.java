package org.rest.apirest_barbershop.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.rest.apirest_barbershop.dto.erro.ErroValidacaoDTO;
import org.rest.apirest_barbershop.dto.dashboard.DashboardResponseDTO;
import org.rest.apirest_barbershop.dto.configuracao.ConfiguracaoRequestDTO;
import org.rest.apirest_barbershop.dto.configuracao.ConfiguracaoResponseDTO;
import org.rest.apirest_barbershop.dto.usuario.UsuarioResponseDTO;
import org.rest.apirest_barbershop.service.DashboardService;
import org.rest.apirest_barbershop.service.ConfiguracaoService;
import org.rest.apirest_barbershop.service.UsuarioService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Tag(name = "Administração", description = "Somente ADMIN")
public class AdminController {

    private final UsuarioService usuarioService;
    private final DashboardService dashboardService;
    private final ConfiguracaoService configuracaoService;

    @Operation(summary = "Busca as configurações gerais da barbearia")
    @ApiResponse(responseCode = "200", description = "Configurações atuais")
    @GetMapping("/configuracoes")
    public ResponseEntity<ConfiguracaoResponseDTO> buscarConfiguracoes() {
        return ResponseEntity.ok(configuracaoService.buscarConfiguracoes());
    }

    @Operation(summary = "Substitui as configurações gerais da barbearia")
    @ApiResponse(responseCode = "200", description = "Configurações atualizadas")
    @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ErroValidacaoDTO.class)))
    @PutMapping("/configuracoes")
    public ResponseEntity<ConfiguracaoResponseDTO> atualizarConfiguracoes(@RequestBody @Valid ConfiguracaoRequestDTO dto) {
        return ResponseEntity.ok(configuracaoService.atualizarConfiguracoes(dto));
    }

    @Operation(summary = "Lista os clientes com o total de atendimentos concluídos")
    @ApiResponse(responseCode = "200", description = "Clientes")
    @GetMapping("/clientes")
    public ResponseEntity<List<UsuarioResponseDTO>> listarClientes() {
        return ResponseEntity.ok(usuarioService.listarClientes());
    }

    @Operation(summary = "Indicadores do painel", description = "Considera apenas agendamentos concluídos.")
    @ApiResponse(responseCode = "200", description = "Faturamento, ticket médio, desempenho por profissional e mix de serviços")
    @GetMapping("/dashboard")
    public ResponseEntity<DashboardResponseDTO> buscarDashboard() {
        return ResponseEntity.ok(dashboardService.gerarDashboard());
    }
}
