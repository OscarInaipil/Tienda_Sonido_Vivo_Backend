package cl.duoc.sonidovivo.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GatewayConfig {

    @Bean
    public RouteLocator rutasGateway(RouteLocatorBuilder builder) {
        return builder.routes()
                .route("ms-auth", r -> r
                        .path("/api/v1/auth/**", "/api/v1/usuarios/**")
                        .uri("lb://ms-auth"))
                .route("ms-catalogo", r -> r
                        .path("/api/v1/productos/**", "/api/v2/productos/**", "/api/v1/categorias/**", "/api/v1/estado")
                        .uri("lb://ms-catalogo"))
                .route("ms-ventas", r -> r
                        .path("/api/v1/boletas/**", "/api/v1/reportes/**")
                        .uri("lb://ms-ventas"))
                .route("openapi-ms-auth", r -> r
                        .path("/v3/api-docs/ms-auth")
                        .filters(f -> f.setPath("/v3/api-docs"))
                        .uri("lb://ms-auth"))
                .route("openapi-ms-catalogo", r -> r
                        .path("/v3/api-docs/ms-catalogo")
                        .filters(f -> f.setPath("/v3/api-docs"))
                        .uri("lb://ms-catalogo"))
                .route("openapi-ms-ventas", r -> r
                        .path("/v3/api-docs/ms-ventas")
                        .filters(f -> f.setPath("/v3/api-docs"))
                        .uri("lb://ms-ventas"))
                .build();
    }
}
