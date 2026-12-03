package org.rest.apirest_barbershop.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.rest.apirest_barbershop.dto.home.HomeResponseDTO;
import org.rest.apirest_barbershop.model.Usuario;
import org.rest.apirest_barbershop.service.HomeService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/home")
@RequiredArgsConstructor
@Tag(name = "Home", description = "Dados agregados da tela inicial")
public class HomeController {

    private final HomeService homeService;

    @Operation(summary = "Dados da tela inicial do usuário logado",
            description = "Configurações, serviços, profissionais e os agendamentos do próprio usuário.")
    @ApiResponse(responseCode = "200", description = "Dados da home")
    @GetMapping
    public ResponseEntity<HomeResponseDTO> obterDadosHome(@AuthenticationPrincipal Usuario usuario) {
        return ResponseEntity.ok(homeService.obterDadosHome(usuario));
    }
}
