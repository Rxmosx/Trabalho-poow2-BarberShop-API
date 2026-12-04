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

                        Autenticação: faça `POST /api/usuarios/login`; o JWT volta num cookie HttpOnly
                        que o navegador reenvia sozinho.
                        
                        """,
                contact = @Contact(name = "BarberShop", email = "barbershop@gmail.com")
        ),
        security = {@SecurityRequirement(name = "cookieAuth"), @SecurityRequirement(name = "bearerAuth")}
)
public class OpenApiConfig {
}
