package org.rest.apirest_barbershop.config;

import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import org.rest.apirest_barbershop.dto.erro.ErroResponseDTO;
import org.rest.apirest_barbershop.dto.erro.ErroValidacaoDTO;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "API Barbearia",
                version = "1.0",
                description = """
                        Agendamento de serviços de barbearia.

                        **Autenticação:** faça `POST /api/usuarios/login`; o JWT volta num cookie HttpOnly
                        (`token`) que o navegador reenvia sozinho. Clientes sem navegador podem enviar
                        `Authorization: Bearer <jwt>`.

                        **Erros:** todos seguem o formato `ErroResponseDTO` (ou `ErroValidacaoDTO` no 400 de validação).""",
                contact = @Contact(name = "Suporte", email = "suporte@gmail.com")
        ),
        security = {@SecurityRequirement(name = "cookieAuth"), @SecurityRequirement(name = "bearerAuth")}
)
@SecurityScheme(
        name = "cookieAuth", type = SecuritySchemeType.APIKEY, in = SecuritySchemeIn.COOKIE, paramName = "token",
        description = "Cookie HttpOnly definido por POST /api/usuarios/login"
)
@SecurityScheme(
        name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT",
        description = "Alternativa ao cookie: Authorization: Bearer <jwt>"
)
public class OpenApiConfig {

    /** Registra os schemas de erro em components, para que as respostas padrao possam referencia-los. */
    @Bean
    public OpenApiCustomizer schemasDeErro() {
        return openApi -> {
            var components = openApi.getComponents();
            for (Class<?> tipo : new Class<?>[]{ErroResponseDTO.class, ErroValidacaoDTO.class}) {
                Map<String, Schema> schemas = ModelConverters.getInstance().readAll(tipo);
                schemas.forEach(components::addSchemas);
            }
        };
    }

    /**
     * Declara uma vez so as respostas que qualquer endpoint pode devolver (401, 403, 500),
     * em vez de repetir @ApiResponse em todos os metodos. Os controllers anotam so o que e
     * especifico de cada operacao (sucesso, 404, 409...).
     */
    @Bean
    public OperationCustomizer respostasDeErroPadrao() {
        return (operation, handlerMethod) -> {
            ApiResponses respostas = operation.getResponses();
            boolean publico = operation.getSecurity() != null && operation.getSecurity().isEmpty();
            if (!publico) {
                respostas.addApiResponse("401", erro("Não autenticado (cookie/token ausente, inválido ou expirado)"));
                respostas.addApiResponse("403", erro("Sem permissão para este recurso"));
            }
            respostas.addApiResponse("500", erro("Erro interno no servidor"));
            return operation;
        };
    }

    private ApiResponse erro(String descricao) {
        Schema<?> schema = new Schema<>().$ref("#/components/schemas/ErroResponseDTO");
        return new ApiResponse().description(descricao)
                .content(new Content().addMediaType("application/json", new MediaType().schema(schema)));
    }
}
