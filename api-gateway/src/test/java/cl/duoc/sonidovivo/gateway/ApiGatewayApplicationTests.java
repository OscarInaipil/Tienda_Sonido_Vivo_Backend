package cl.duoc.sonidovivo.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "eureka.client.enabled=false"
)
class ApiGatewayApplicationTests {

    @Autowired
    private RouteLocator routeLocator;

    @LocalServerPort
    private int port;

    @Test
    void contextoCargaConLasSeisRutasConfiguradas() {
        List<Route> rutas = routeLocator.getRoutes().collectList().block();

        assertThat(rutas).isNotNull();
        assertThat(rutas).extracting(Route::getId).containsExactlyInAnyOrder(
                "ms-auth",
                "ms-catalogo",
                "ms-ventas",
                "openapi-ms-auth",
                "openapi-ms-catalogo",
                "openapi-ms-ventas"
        );
    }

    @Test
    void swaggerConfigYCorsRespondenCorrectamente() {
        WebTestClient client = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();

        client.get()
                .uri("/v3/api-docs/swagger-config")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.urls[?(@.name=='ms-auth')].url").isEqualTo("/v3/api-docs/ms-auth")
                .jsonPath("$.urls[?(@.name=='ms-catalogo')].url").isEqualTo("/v3/api-docs/ms-catalogo")
                .jsonPath("$.urls[?(@.name=='ms-ventas')].url").isEqualTo("/v3/api-docs/ms-ventas");

        client.options()
                .uri("/api/v1/productos")
                .header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "GET")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("Access-Control-Allow-Origin", "http://localhost:5173");
    }

    @Test
    void bloqueaRutasInternasCon403() {
        WebTestClient client = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();

        client.post()
                .uri("/api/v1/productos/interno/descontar-stock")
                .exchange()
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.status").isEqualTo(403)
                .jsonPath("$.error").isEqualTo("Prohibido");

        client.post()
                .uri("/api/v1/productos/interno/restaurar-stock")
                .exchange()
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.status").isEqualTo(403);

        client.get()
                .uri("/api/v1/usuarios/interno/c.pizarro@duoc.cl")
                .exchange()
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.status").isEqualTo(403)
                .jsonPath("$.error").isEqualTo("Prohibido");

        client.get()
                .uri("/api/v1/usuarios//interno/c.pizarro@duoc.cl")
                .exchange()
                .expectStatus().isForbidden();

        client.post()
                .uri(URI.create("http://localhost:" + port + "/api/v1/productos/%69nterno/descontar-stock"))
                .exchange()
                .expectStatus().isForbidden();

        client.get()
                .uri(URI.create("http://localhost:" + port + "/api/v1/usuarios/%69nterno/c.pizarro@duoc.cl"))
                .exchange()
                .expectStatus().isForbidden();
    }
}
