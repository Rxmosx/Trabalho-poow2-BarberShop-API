package org.rest.apirest_barbershop.service;

import lombok.RequiredArgsConstructor;
import org.rest.apirest_barbershop.dto.usuario.LoginRequestDTO;
import org.rest.apirest_barbershop.dto.usuario.LoginResultado;
import org.rest.apirest_barbershop.dto.usuario.UsuarioResponseDTO;
import org.rest.apirest_barbershop.exception.CredenciaisInvalidasException;
import org.rest.apirest_barbershop.model.Usuario;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

/** Login: confere as credenciais no Spring Security e emite o JWT. */
@Service
@RequiredArgsConstructor
public class AutenticacaoService {

    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;

    public LoginResultado autenticar(LoginRequestDTO dto) {
        Usuario usuario;
        try {
            var autenticacao = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(dto.email(), dto.senha()));
            usuario = (Usuario) autenticacao.getPrincipal();
        } catch (AuthenticationException e) {
            // Mesma mensagem para e-mail inexistente, senha errada e conta inativa: nao revela qual foi.
            throw new CredenciaisInvalidasException("E-mail ou senha inválidos");
        }
        return new LoginResultado(tokenService.gerarToken(usuario), UsuarioResponseDTO.fromEntity(usuario));
    }
}
