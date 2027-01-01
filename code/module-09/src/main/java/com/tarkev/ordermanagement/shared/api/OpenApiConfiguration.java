package com.tarkev.ordermanagement.shared.api;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {

    @Bean
    OpenAPI orderManagementOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Order Management API")
                .version("1.0.0")
                .description("HTTP API for product browsing, inventory "
                        + "administration, order workflows and payment."));
    }
}
