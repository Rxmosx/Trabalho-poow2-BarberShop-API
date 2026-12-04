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
import org.rest.apirest_barbershop.dto.profissional.ProfissionalRequestDTO;
import org.rest.apirest_barbershop.dto.profissional.ProfissionalResponseDTO;
import org.rest.apirest_barbershop.service.ProfissionalService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/profissionais")
@RequiredArgsConstructor
@Tag(name = "Profissionais", description = "Profissionais da barbearia. Leitura para qualquer usuário logado; escrita só para ADMIN.")
public class ProfissionalController {

    private final ProfissionalService service;

    @Operation(summary = "Lista os profissionais")
    @ApiResponse(responseCode = "200", description = "Lista de profissionais")
    @GetMapping
    public ResponseEntity<List<ProfissionalResponseDTO>> listar() {
        return ResponseEntity.ok(service.listar());
    }

    @Operation(summary = "Busca um profissional pelo id")
    @ApiResponse(responseCode = "200", description = "Profissional encontrado")
    @ApiResponse(responseCode = "404", description = "Profissional não encontrado",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @GetMapping("/{id}")
    public ResponseEntity<ProfissionalResponseDTO> buscarPorId(@Parameter(description = "Id do profissional") @PathVariable Long id) {
        return ResponseEntity.ok(service.buscarPorId(id));
    }

    @Operation(summary = "Cria um profissional (ADMIN)")
    @ApiResponse(responseCode = "201", description = "Profissional criado")
    @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ErroValidacaoDTO.class)))
    @PostMapping
    public ResponseEntity<ProfissionalResponseDTO> criar(@RequestBody @Valid ProfissionalRequestDTO dto) {
        ProfissionalResponseDTO salvo = service.criar(dto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(salvo.idProfissional()).toUri();
        return ResponseEntity.created(location).body(salvo);
    }

    @Operation(summary = "Substitui os dados de um profissional (ADMIN)",
            description = "Não altera o estado ativo/inativo; use /ativar e /desativar.")
    @ApiResponse(responseCode = "200", description = "Profissional atualizado")
    @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ErroValidacaoDTO.class)))
    @ApiResponse(responseCode = "404", description = "Profissional não encontrado",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @PutMapping("/{id}")
    public ResponseEntity<ProfissionalResponseDTO> atualizar(@PathVariable Long id,
                                                             @RequestBody @Valid ProfissionalRequestDTO dto) {
        return ResponseEntity.ok(service.atualizar(id, dto));
    }

    @Operation(summary = "Ativa um profissional (ADMIN)")
    @ApiResponse(responseCode = "204", description = "Profissional ativado")
    @ApiResponse(responseCode = "404", description = "Profissional não encontrado",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @PatchMapping("/{id}/ativar")
    public ResponseEntity<Void> ativar(@PathVariable Long id) {
        service.ativar(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Desativa um profissional (ADMIN)")
    @ApiResponse(responseCode = "204", description = "Profissional desativado")
    @ApiResponse(responseCode = "404", description = "Profissional não encontrado",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @PatchMapping("/{id}/desativar")
    public ResponseEntity<Void> desativar(@PathVariable Long id) {
        service.desativar(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Exclui um profissional (ADMIN)", description = "Falha com 409 se existirem agendamentos para ele.")
    @ApiResponse(responseCode = "204", description = "Profissional excluído")
    @ApiResponse(responseCode = "404", description = "Profissional não encontrado",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @ApiResponse(responseCode = "409", description = "Profissional possui agendamentos",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        service.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
