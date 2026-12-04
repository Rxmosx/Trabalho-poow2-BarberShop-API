package org.rest.apirest_barbershop.config;

import lombok.RequiredArgsConstructor;
import org.rest.apirest_barbershop.model.Role;
import org.rest.apirest_barbershop.model.Usuario;
import org.rest.apirest_barbershop.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cria o primeiro ADMIN a partir de ADMIN_EMAIL / ADMIN_PASSWORD. Sem isso nao ha como
 * chegar em /api/admin/**, ja que o cadastro publico so cria clientes. A senha vem do
 * ambiente: nunca fica em migration nem no repositorio. Sem as variaveis, nada acontece.
 */
@Component
@RequiredArgsConstructor
public class AdminInicializador implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInicializador.class);
    private static final int SENHA_MINIMA = 8;

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final AdminProperties admin;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!admin.configurado()) {
            return; // nao configurado: nenhum admin e criado
        }
        if (admin.password().length() < SENHA_MINIMA) {
            throw new IllegalStateException("app.admin.password (ADMIN_PASSWORD) deve ter ao menos "
                    + SENHA_MINIMA + " caracteres");
        }
        if (repository.existsByEmail(admin.email())) {
            return;
        }
        repository.save(new Usuario(admin.nome(), admin.email(), passwordEncoder.encode(admin.password()), Role.ADMIN));
        log.info("Usuario ADMIN '{}' criado a partir da configuracao app.admin.*", admin.email());
    }
}
