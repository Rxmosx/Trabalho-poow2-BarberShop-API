package org.rest.apirest_barbershop.config;

import org.rest.apirest_barbershop.model.Role;
import org.rest.apirest_barbershop.model.Usuario;
import org.rest.apirest_barbershop.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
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
public class AdminInicializador implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInicializador.class);
    private static final int SENHA_MINIMA = 8;

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final String nome;
    private final String email;
    private final String senha;

    public AdminInicializador(UsuarioRepository repository,
                              PasswordEncoder passwordEncoder,
                              @Value("${app.admin.nome:Administrador}") String nome,
                              @Value("${app.admin.email:}") String email,
                              @Value("${app.admin.password:}") String senha) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.nome = nome;
        this.email = email;
        this.senha = senha;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (email.isBlank() || senha.isBlank()) {
            return; // nao configurado: nenhum admin e criado
        }
        if (senha.length() < SENHA_MINIMA) {
            throw new IllegalStateException("app.admin.password (ADMIN_PASSWORD) deve ter ao menos "
                    + SENHA_MINIMA + " caracteres");
        }
        if (repository.existsByEmail(email)) {
            return;
        }
        repository.save(new Usuario(nome, email, passwordEncoder.encode(senha), Role.ADMIN));
        log.info("Usuario ADMIN '{}' criado a partir da configuracao app.admin.*", email);
    }
}
