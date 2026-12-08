package cl.duoc.sonidovivo.catalogo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.duoc.sonidovivo.catalogo.controller.EstadoController;
import cl.duoc.sonidovivo.catalogo.dto.MovimientoStockDTO;
import cl.duoc.sonidovivo.catalogo.repository.CategoriaRepository;
import cl.duoc.sonidovivo.catalogo.repository.ProductoRepository;
import cl.duoc.sonidovivo.catalogo.service.ProductoService;
import cl.duoc.sonidovivo.common.excepcion.ConflictoException;
import cl.duoc.sonidovivo.common.excepcion.RecursoNoEncontradoException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.client.RestClient;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:catalogo_test;MODE=MySQL",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "eureka.client.enabled=false"
        }
)
class MsCatalogoApplicationTests {

    @LocalServerPort
    private int port;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private EstadoController estadoController;

    @Autowired
    private ProductoService productoService;

    @Test
    void contextoCargaDataSqlConDiezCategoriasYCincuentaYUnProductos() {
        assertThat(categoriaRepository.count()).isEqualTo(10L);
        assertThat(productoRepository.count()).isEqualTo(51L);

        Map<String, Object> estado = estadoController.estado();
        assertThat(estado.get("estado")).isEqualTo("ok");
        assertThat(estado.get("productosEnBaseDeDatos")).isEqualTo(51L);
    }

    @Test
    void descontarStockHaceRollbackSiFallaProductoPosterior() {
        int stockInicial = productoRepository.findById("GA001").orElseThrow().getStock();

        assertThatThrownBy(() -> productoService.descontarStock(List.of(
                new MovimientoStockDTO("GA001", 2),
                new MovimientoStockDTO("NO999", 1)
        ))).isInstanceOf(RecursoNoEncontradoException.class);

        assertThat(productoRepository.findById("GA001").orElseThrow().getStock()).isEqualTo(stockInicial);

        assertThatThrownBy(() -> productoService.descontarStock(List.of(
                new MovimientoStockDTO("GA001", 2),
                new MovimientoStockDTO("GE005", 99)
        ))).isInstanceOf(ConflictoException.class);

        assertThat(productoRepository.findById("GA001").orElseThrow().getStock()).isEqualTo(stockInicial);
    }

    @Test
    void openApiNoExponeEndpointsInternosDeStock() {
        String openApi = RestClient.create("http://localhost:" + port)
                .get()
                .uri("/v3/api-docs")
                .retrieve()
                .body(String.class);

        assertThat(openApi).contains("/api/v1/productos");
        assertThat(openApi).doesNotContain("/interno/");
    }
}
