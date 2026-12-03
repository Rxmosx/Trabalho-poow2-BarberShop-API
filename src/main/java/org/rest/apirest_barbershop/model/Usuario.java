package org.rest.apirest_barbershop.model;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "usuario")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Usuario implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    private Long idUsuario;

    /** Identificador publico: o id sequencial nunca sai da API. */
    @UuidGenerator
    @Column(nullable = false, updatable = false, unique = true)
    private UUID uuid;

    @Column(name = "nome_usuario", nullable = false, length = 30)
    private String nome;

    @Column(name = "email", nullable = false, unique = true, length = 40)
    private String email;

    @Column(name = "senha", nullable = false, length = 72)
    private String senha;

    @Column(name = "ativo", nullable = false)
    private boolean ativo = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    /** @param senhaCodificada senha ja codificada (BCrypt); nunca o texto puro. */
    public Usuario(String nome, String email, String senhaCodificada, Role role) {
        this.nome = nome;
        this.email = email;
        this.senha = senhaCodificada;
        this.role = role;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    // ---- UserDetails ------------------------------------------------------

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return senha;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isEnabled() {
        return ativo;
    }
}
