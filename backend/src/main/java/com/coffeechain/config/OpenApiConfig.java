package com.coffeechain.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";

    @Bean
    public OpenAPI coffeeChainOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Coffee Chain API")
                        .version("1.0")
                        .description(" Đóng gói backend chuỗi cà phê: đặt hàng, thanh toán Zalo Checkout, "
                                + "ví hoàn tiền, voucher, loyalty, phân khúc và gợi ý. "
                                + "Bấm Authorize và dán JWT (không cần gõ chữ Bearer)."))
                .components(new Components().addSecuritySchemes(BEARER,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}