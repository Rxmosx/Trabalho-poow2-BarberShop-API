package org.rest.apirest_barbershop.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.rest.apirest_barbershop.dto.erro.ErroResponseDTO;
import org.rest.apirest_barbershop.dto.erro.ErroValidacaoDTO;
import org.rest.apirest_barbershop.dto.usuario.LoginRequestDTO;
import org.rest.apirest_barbershop.dto.usuario.LoginResultado;
import org.rest.apirest_barbershop.dto.usuario.UsuarioCadastroRequestDTO;
import org.rest.apirest_barbershop.dto.usuario.UsuarioResponseDTO;
import org.rest.apirest_barbershop.model.Usuario;
import org.rest.apirest_barbershop.security.AuthCookieService;
import org.rest.apirest_barbershop.service.AutenticacaoService;
import org.rest.apirest_barbershop.service.UsuarioService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.UUID;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
@Tag(name = "Usuários", description = "Cadastro, login e dados do usuário autenticado")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final AutenticacaoService autenticacaoService;
    private final AuthCookieService cookieService;

    @SecurityRequirements
    @Operation(summary = "Cadastra um cliente", description = "Público. Todo cadastro novo recebe o perfil CLIENTE.")
    @ApiResponse(responseCode = "201", description = "Cliente criado")
    @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ErroValidacaoDTO.class)))
    @ApiResponse(responseCode = "409", description = "E-mail já cadastrado",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @PostMapping
    public ResponseEntity<UsuarioResponseDTO> criar(@RequestBody @Valid UsuarioCadastroRequestDTO dto) {
        UsuarioResponseDTO usuarioSalvo = usuarioService.criar(dto);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{uuid}").buildAndExpand(usuarioSalvo.uuid()).toUri();
        return ResponseEntity.created(location).body(usuarioSalvo);
    }

    @SecurityRequirements
    @Operation(summary = "Autentica o usuário",
            description = "Devolve os dados do usuário e grava o JWT no cookie HttpOnly `token`.")
    @ApiResponse(responseCode = "200", description = "Autenticado; cookie definido")
    @ApiResponse(responseCode = "400", description = "Dados inválidos",
            content = @Content(schema = @Schema(implementation = ErroValidacaoDTO.class)))
    @ApiResponse(responseCode = "401", description = "E-mail ou senha inválidos, ou conta inativa",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @PostMapping("/login")
    public ResponseEntity<UsuarioResponseDTO> login(@RequestBody @Valid LoginRequestDTO dto,
                                                    HttpServletResponse response) {
        LoginResultado login = autenticacaoService.autenticar(dto);
        response.addHeader(HttpHeaders.SET_COOKIE, cookieService.criar(login.token()).toString());
        return ResponseEntity.ok(login.usuario());
    }

    @Operation(summary = "Dados do usuário autenticado")
    @ApiResponse(responseCode = "200", description = "Usuário logado")
    @GetMapping("/me")
    public ResponseEntity<UsuarioResponseDTO> buscarUsuarioLogado(@AuthenticationPrincipal Usuario usuarioLogado) {
        return ResponseEntity.ok(UsuarioResponseDTO.fromEntity(usuarioLogado));
    }

    @Operation(summary = "Busca um usuário pelo uuid",
            description = "Um cliente só consegue consultar o próprio cadastro; o ADMIN consulta qualquer um.")
    @ApiResponse(responseCode = "200", description = "Usuário encontrado")
    @ApiResponse(responseCode = "404", description = "Usuário não encontrado",
            content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    @GetMapping("/{uuid}")
    public ResponseEntity<UsuarioResponseDTO> buscarPorUuid(@PathVariable UUID uuid,
                                                            @AuthenticationPrincipal Usuario solicitante) {
        return ResponseEntity.ok(usuarioService.buscarPorUuid(uuid, solicitante));
    }

    @SecurityRequirements
    @Operation(summary = "Encerra a sessão", description = "Expira o cookie do token. Público: funciona mesmo com a sessão já expirada.")
    @ApiResponse(responseCode = "204", description = "Cookie removido")
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookieService.expirar().toString());
        return ResponseEntity.noContent().build();
    }
}
