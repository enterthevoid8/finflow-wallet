package com.finflow.wallet.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String BEARER_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI finFlowOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("FinFlow Wallet API")
                        .description("Digital wallet & payments platform — deposits, withdrawals "
                                + "and peer-to-peer transfers with a double-entry ledger.")
                        .version("v1")
                        .contact(new Contact().name("FinFlow Engineering").email("api@finflow.com"))
                        .license(new License().name("Apache-2.0")))
                .components(new Components().addSecuritySchemes(BEARER_SCHEME,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}
