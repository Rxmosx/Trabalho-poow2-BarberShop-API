package org.rest.apirest_barbershop.security;

import lombok.RequiredArgsConstructor;
import org.rest.apirest_barbershop.model.Role;
import org.rest.apirest_barbershop.repository.UsuarioRepository;
import org.rest.apirest_barbershop.service.TokenService;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfigurations {

    private static final String ADMIN = Role.ADMIN.name();

    private final SecurityProperties properties;
    private final SecurityFailureHandler failureHandler;

    @Bean
    public SecurityFilter securityFilter(TokenService tokenService, UsuarioRepository usuarioRepository,
                                         AuthCookieService cookieService) {
        return new SecurityFilter(tokenService, usuarioRepository, cookieService);
    }

    // O filtro ja roda dentro do SecurityFilterChain; sem isto o Boot o registraria uma segunda vez.
    @Bean
    public FilterRegistrationBean<SecurityFilter> securityFilterRegistration(SecurityFilter filter) {
        FilterRegistrationBean<SecurityFilter> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, SecurityFilter securityFilter) throws Exception {

        return http
                // CSRF desligado: a API e stateless e o cookie do JWT usa SameSite=Strict (ver SecurityProperties).
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(failureHandler)
                        .accessDeniedHandler(failureHandler))
                .authorizeHttpRequests(req -> {
                    // publico
                    req.requestMatchers(HttpMethod.POST, "/api/usuarios/login", "/api/usuarios", "/api/usuarios/logout").permitAll();
                    req.requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/api-docs", "/api-docs/**").permitAll();

                    // somente ADMIN (a ordem importa: a primeira regra que casa vence)
                    req.requestMatchers("/api/admin/**").hasRole(ADMIN);
                    req.requestMatchers(HttpMethod.PATCH, "/api/agendamentos/*/concluir").hasRole(ADMIN);
                    req.requestMatchers(HttpMethod.GET, "/api/agendamentos/verificar-dependencia").hasRole(ADMIN);
                    req.requestMatchers(
                            HttpMethod.POST, "/api/servicos", "/api/profissionais").hasRole(ADMIN);
                    req.requestMatchers(
                            HttpMethod.PUT, "/api/servicos/*", "/api/profissionais/*").hasRole(ADMIN);
                    req.requestMatchers(
                            HttpMethod.PATCH, "/api/servicos/*/*", "/api/profissionais/*/*").hasRole(ADMIN);
                    req.requestMatchers(
                            HttpMethod.DELETE, "/api/servicos/*", "/api/profissionais/*").hasRole(ADMIN);

                    // o resto exige login; a posse de cada recurso e checada nos services
                    req.anyRequest().authenticated();
                })
                .addFilterBefore(securityFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(properties.cors().allowedOrigins());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true); // necessario para o cookie atravessar a origem

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
