package org.rest.apirest_barbershop.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.rest.apirest_barbershop.dto.agendamento.AgendamentoRequestDTO;
import org.rest.apirest_barbershop.dto.agendamento.AgendamentoResponseDTO;
import org.rest.apirest_barbershop.dto.erro.ErroResponseDTO;
import org.rest.apirest_barbershop.dto.erro.ErroValidacaoDTO;
import org.rest.apirest_barbershop.model.Usuario;
import org.rest.apirest_barbershop.service.AgendamentoService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/agendamentos")
@RequiredArgsConstructor
@Tag(name = "Agendamentos", description = "Cada cliente só enxerga e altera os próprios agendamentos; o ADMIN enxerga todos.")
public class AgendamentoController {

    private final AgendamentoService agendamentoService;

    @Operation(summary = "Cria um agendamento para o usuário logado",
            description = "O cliente é sempre o usuário autenticado. O horário precisa estar na grade de atendimento, "
                    + "o serviço precisa caber antes do fechamento e o profissional não pode ter outro agendamento no período.")
    @ApiResponse(responseCode = "201", description = "Agendamento criado")
    @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ErroValidacaoDTO.class)))
    @ApiResponse(responseCode = "404", description = "Serviço ou profissional não encontrado",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @ApiResponse(responseCode = "409", description = "Profissional já ocupado no horário",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @ApiResponse(responseCode = "422", description = "Regra de negócio violada (passado, fora da grade, serviço/profissional inativo)",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @PostMapping
    public ResponseEntity<AgendamentoResponseDTO> criarAgendamento(@RequestBody @Valid AgendamentoRequestDTO dto,
                                                                   @AuthenticationPrincipal Usuario usuario) {
        AgendamentoResponseDTO criado = agendamentoService.criarAgendamento(usuario, dto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{uuid}").buildAndExpand(criado.uuid_agendamento()).toUri();
        return ResponseEntity.created(location).body(criado);
    }

    @Operation(summary = "Lista agendamentos",
            description = "Cliente: sempre os próprios. ADMIN: todos, ou os de um cliente se `usuarioUuid` for informado.")
    @ApiResponse(responseCode = "200", description = "Lista de agendamentos, do mais recente para o mais antigo")
    @GetMapping
    public ResponseEntity<List<AgendamentoResponseDTO>> listar(
            @Parameter(description = "uuid do cliente (apenas ADMIN; ignorado para clientes)")
            @RequestParam(name = "usuarioUuid", required = false) UUID usuarioUuid,
            @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(agendamentoService.listar(usuario, usuarioUuid));
    }

    @Operation(summary = "Busca um agendamento pelo uuid")
    @ApiResponse(responseCode = "200", description = "Agendamento encontrado")
    @ApiResponse(responseCode = "403", description = "O agendamento pertence a outro cliente",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @ApiResponse(responseCode = "404", description = "Agendamento não encontrado",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @GetMapping("/{uuid}")
    public ResponseEntity<AgendamentoResponseDTO> buscarPorUuid(@PathVariable UUID uuid,
                                                                @AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(agendamentoService.buscarPorUuid(uuid, usuario));
    }

    @Operation(summary = "Lista os horários livres de um profissional em uma data",
            description = "Com `servicoId`, só devolve horários em que o serviço inteiro cabe. Horários passados não são listados.")
    @ApiResponse(responseCode = "200", description = "Horários disponíveis")
    @ApiResponse(responseCode = "404", description = "Profissional ou serviço não encontrado",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @GetMapping("/horarios-disponiveis")
    public ResponseEntity<List<LocalDateTime>> listarHorariosDisponiveis(
            @Parameter(description = "Id do profissional", required = true)
            @RequestParam("profissionalId") Long profissionalId,
            @Parameter(description = "Data no formato yyyy-MM-dd", example = "2030-01-15", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
            @Parameter(description = "Id do serviço pretendido (considera a duração)")
            @RequestParam(name = "servicoId", required = false) Long servicoId) {
        return ResponseEntity.ok(agendamentoService.listarHorariosDisponiveis(data, profissionalId, servicoId));
    }

    @Operation(summary = "Verifica se um serviço/profissional tem agendamentos confirmados (ADMIN)",
            description = "Usado antes de excluir ou desativar. `tipo` = `profissionais` ou, para qualquer outro valor, serviços.")
    @ApiResponse(responseCode = "200", description = "Sem agendamentos vinculados")
    @ApiResponse(responseCode = "409", description = "Existem agendamentos vinculados")
    @GetMapping("/verificar-dependencia")
    public ResponseEntity<Map<String, String>> checarDependencia(@RequestParam Long id, @RequestParam String tipo) {
        if (agendamentoService.possuiAgendamentos(id, tipo)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of(
                            "status", "bloqueado",
                            "mensagem", "Existem agendamentos vinculados a este registro."));
        }
        return ResponseEntity.ok(Map.of("status", "liberado"));
    }

    @Operation(summary = "Cancela um agendamento",
            description = "O registro é mantido com status Cancelado e o horário é liberado. "
                    + "Só agendamentos Confirmados podem ser cancelados.")
    @ApiResponse(responseCode = "204", description = "Agendamento cancelado")
    @ApiResponse(responseCode = "403", description = "O agendamento pertence a outro cliente",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @ApiResponse(responseCode = "404", description = "Agendamento não encontrado",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @ApiResponse(responseCode = "422", description = "O agendamento não está Confirmado",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @DeleteMapping("/{uuid}")
    public ResponseEntity<Void> cancelarAgendamento(@PathVariable UUID uuid,
                                                    @AuthenticationPrincipal Usuario usuario) {
        agendamentoService.cancelarAgendamento(uuid, usuario);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Marca um agendamento como concluído (ADMIN)",
            description = "Só agendamentos concluídos entram no faturamento do dashboard.")
    @ApiResponse(responseCode = "204", description = "Agendamento concluído")
    @ApiResponse(responseCode = "404", description = "Agendamento não encontrado",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @ApiResponse(responseCode = "422", description = "O agendamento não está Confirmado",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @PatchMapping("/{uuid}/concluir")
    public ResponseEntity<Void> concluirAgendamento(@PathVariable UUID uuid) {
        agendamentoService.concluirAgendamento(uuid);
        return ResponseEntity.noContent().build();
    }
}
