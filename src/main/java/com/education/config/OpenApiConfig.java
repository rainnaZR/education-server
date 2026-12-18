package com.education.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI 文档配置：提供基础接口信息与 Bearer JWT 鉴权方案，供 Swagger UI 与前端类型生成使用。
 */
@Configuration
public class OpenApiConfig {

    private static final String SECURITY_SCHEME_NAME = "bearerAuth";

    /**
     * 构建 OpenAPI 文档定义。
     *
     * @return OpenAPI 配置实例
     */
    @Bean
    public OpenAPI educationOpenApi() {
        SecurityScheme bearerScheme = new SecurityScheme()
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .description("登录接口返回的 token，格式：Bearer <token>");
        return new OpenAPI()
                .info(new Info()
                        .title("education-server API")
                        .description("教育项目后端接口文档")
                        .version("1.0.0"))
                .components(new Components().addSecuritySchemes(SECURITY_SCHEME_NAME, bearerScheme))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME));
    }
}
