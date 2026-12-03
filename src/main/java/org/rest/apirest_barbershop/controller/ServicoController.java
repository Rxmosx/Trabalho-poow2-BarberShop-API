package org.rest.apirest_barbershop.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.rest.apirest_barbershop.dto.erro.ErroResponseDTO;
import org.rest.apirest_barbershop.dto.erro.ErroValidacaoDTO;
import org.rest.apirest_barbershop.dto.servico.ServicoRequestDTO;
import org.rest.apirest_barbershop.dto.servico.ServicoResponseDTO;
import org.rest.apirest_barbershop.service.ServicoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/servicos")
@RequiredArgsConstructor
@Tag(name = "Serviços", description = "Catálogo de serviços. Leitura para qualquer usuário logado; escrita só para ADMIN.")
public class ServicoController {

    private final ServicoService service;

    @Operation(summary = "Lista os serviços")
    @ApiResponse(responseCode = "200", description = "Lista de serviços")
    @GetMapping
    public ResponseEntity<List<ServicoResponseDTO>> listar() {
        return ResponseEntity.ok(service.listar());
    }

    @Operation(summary = "Busca um serviço pelo id")
    @ApiResponse(responseCode = "200", description = "Serviço encontrado")
    @ApiResponse(responseCode = "404", description = "Serviço não encontrado",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @GetMapping("/{id}")
    public ResponseEntity<ServicoResponseDTO> buscarPorId(@Parameter(description = "Id do serviço") @PathVariable Long id) {
        return ResponseEntity.ok(service.buscarPorId(id));
    }

    @Operation(summary = "Cria um serviço (ADMIN)")
    @ApiResponse(responseCode = "201", description = "Serviço criado")
    @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ErroValidacaoDTO.class)))
    @PostMapping
    public ResponseEntity<ServicoResponseDTO> criar(@RequestBody @Valid ServicoRequestDTO dto) {
        ServicoResponseDTO salvo = service.inserir(dto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(salvo.idServico()).toUri();
        return ResponseEntity.created(location).body(salvo);
    }

    @Operation(summary = "Substitui os dados de um serviço (ADMIN)",
            description = "Não altera o estado ativo/inativo; use /ativar e /desativar.")
    @ApiResponse(responseCode = "200", description = "Serviço atualizado")
    @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ErroValidacaoDTO.class)))
    @ApiResponse(responseCode = "404", description = "Serviço não encontrado",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @PutMapping("/{id}")
    public ResponseEntity<ServicoResponseDTO> atualizar(@PathVariable Long id,
                                                        @RequestBody @Valid ServicoRequestDTO dto) {
        return ResponseEntity.ok(service.atualizar(id, dto));
    }

    @Operation(summary = "Ativa um serviço (ADMIN)")
    @ApiResponse(responseCode = "204", description = "Serviço ativado")
    @ApiResponse(responseCode = "404", description = "Serviço não encontrado",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @PatchMapping("/{id}/ativar")
    public ResponseEntity<Void> ativar(@PathVariable Long id) {
        service.ativar(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Desativa um serviço (ADMIN)")
    @ApiResponse(responseCode = "204", description = "Serviço desativado")
    @ApiResponse(responseCode = "404", description = "Serviço não encontrado",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @PatchMapping("/{id}/desativar")
    public ResponseEntity<Void> desativar(@PathVariable Long id) {
        service.desativar(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Exclui um serviço (ADMIN)", description = "Falha com 409 se existirem agendamentos para ele.")
    @ApiResponse(responseCode = "204", description = "Serviço excluído")
    @ApiResponse(responseCode = "404", description = "Serviço não encontrado",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @ApiResponse(responseCode = "409", description = "Serviço possui agendamentos",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
