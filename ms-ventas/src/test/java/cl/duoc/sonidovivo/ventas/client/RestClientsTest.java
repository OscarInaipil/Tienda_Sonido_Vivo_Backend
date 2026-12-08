package cl.duoc.sonidovivo.ventas.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServiceUnavailable;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import cl.duoc.sonidovivo.common.excepcion.ConflictoException;
import cl.duoc.sonidovivo.common.excepcion.RecursoNoEncontradoException;
import cl.duoc.sonidovivo.common.excepcion.ServicioNoDisponibleException;
import cl.duoc.sonidovivo.ventas.dto.CategoriaCatalogoDTO;
import cl.duoc.sonidovivo.ventas.dto.ItemStockRespuestaDTO;
import cl.duoc.sonidovivo.ventas.dto.MovimientoStockDTO;
import cl.duoc.sonidovivo.ventas.dto.ProductoCatalogoDTO;
import cl.duoc.sonidovivo.ventas.dto.UsuarioResumenDTO;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

class RestClientsTest {

    private MockRestServiceServer servidorCatalogo;
    private CatalogoRestClient catalogoRestClient;

    private MockRestServiceServer servidorAuth;
    private AuthRestClient authRestClient;

    @BeforeEach
    void prepararClientes() {
        RestClient.Builder catalogoBuilder = RestClient.builder();
        servidorCatalogo = MockRestServiceServer.bindTo(catalogoBuilder).build();
        catalogoRestClient = new CatalogoRestClient(catalogoBuilder);

        RestClient.Builder authBuilder = RestClient.builder();
        servidorAuth = MockRestServiceServer.bindTo(authBuilder).build();
        authRestClient = new AuthRestClient(authBuilder);
    }

    @Test
    void catalogoDescontarYRestaurarStockResponden200() {
        String cuerpoRespuesta = """
                [{"codigo":"GA001","nombre":"Guitarra","categoria":"Guitarras Acústicas","precioUnitario":100000,"cantidad":2,"stockRestante":6}]
                """;
        servidorCatalogo.expect(requestTo("http://ms-catalogo/api/v1/productos/interno/descontar-stock"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(cuerpoRespuesta, MediaType.APPLICATION_JSON));
        servidorCatalogo.expect(requestTo("http://ms-catalogo/api/v1/productos/interno/restaurar-stock"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(cuerpoRespuesta, MediaType.APPLICATION_JSON));

        List<ItemStockRespuestaDTO> descontados = catalogoRestClient.descontarStock(List.of(new MovimientoStockDTO("GA001", 2)));
        assertThat(descontados).hasSize(1);
        assertThat(descontados.get(0).stockRestante()).isEqualTo(6);

        List<ItemStockRespuestaDTO> restaurados = catalogoRestClient.restaurarStock(List.of(new MovimientoStockDTO("GA001", 2)));
        assertThat(restaurados).hasSize(1);
        servidorCatalogo.verify();
    }

    @Test
    void catalogoListarProductosYCategoriasResponden200() {
        servidorCatalogo.expect(requestTo("http://ms-catalogo/api/v1/productos"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        [{"codigo":"GA001","nombre":"Guitarra","marca":"Yamaha","modelo":"F310","descripcion":"Desc","precio":120000,"stock":4,"stockCritico":1,"descuento":0,"imagen":"/img/ga.jpg","categoria":"Guitarras","categoriaId":1}]
                        """, MediaType.APPLICATION_JSON));

        servidorCatalogo.expect(requestTo("http://ms-catalogo/api/v1/categorias"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        [{"id":1,"nombre":"Guitarras","cantidadProductos":1}]
                        """, MediaType.APPLICATION_JSON));

        List<ProductoCatalogoDTO> productos = catalogoRestClient.listarProductos();
        List<CategoriaCatalogoDTO> categorias = catalogoRestClient.listarCategorias();

        assertThat(productos).hasSize(1);
        assertThat(productos.get(0).categoriaId()).isEqualTo(1L);
        assertThat(categorias).hasSize(1);
        assertThat(categorias.get(0).nombre()).isEqualTo("Guitarras");
        servidorCatalogo.verify();
    }

    @Test
    void catalogoTraduce404409400YRespaldosSinJsonAClientExceptions() {
        List<MovimientoStockDTO> items = List.of(new MovimientoStockDTO("XX999", 1));

        servidorCatalogo.expect(requestTo("http://ms-catalogo/api/v1/productos/interno/descontar-stock"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"status\":404,\"error\":\"No encontrado\",\"mensaje\":\"No existe el producto XX999\",\"ruta\":\"/api/v1/productos/interno/descontar-stock\"}"));
        servidorCatalogo.expect(requestTo("http://ms-catalogo/api/v1/productos/interno/descontar-stock"))
                .andRespond(withStatus(HttpStatus.CONFLICT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"status\":409,\"error\":\"Conflicto\",\"mensaje\":\"Stock insuficiente para GA001\",\"ruta\":\"/api/v1/productos/interno/descontar-stock\"}"));
        servidorCatalogo.expect(requestTo("http://ms-catalogo/api/v1/productos/interno/descontar-stock"))
                .andRespond(withBadRequest()
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"status\":400,\"error\":\"Datos inválidos\",\"mensaje\":\"Cantidad inválida\",\"ruta\":\"/api/v1/productos/interno/descontar-stock\"}"));
        servidorCatalogo.expect(requestTo("http://ms-catalogo/api/v1/productos/interno/descontar-stock"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));
        servidorCatalogo.expect(requestTo("http://ms-catalogo/api/v1/productos/interno/descontar-stock"))
                .andRespond(withBadRequest()
                        .contentType(MediaType.TEXT_PLAIN)
                        .body("error plano en texto"));
        servidorCatalogo.expect(requestTo("http://ms-catalogo/api/v1/productos/interno/descontar-stock"))
                .andRespond(withStatus(HttpStatus.CONFLICT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("no-json"));

        assertThatThrownBy(() -> catalogoRestClient.descontarStock(items))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe el producto XX999");

        assertThatThrownBy(() -> catalogoRestClient.descontarStock(items))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("Stock insuficiente para GA001");

        assertThatThrownBy(() -> catalogoRestClient.descontarStock(items))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Cantidad inválida");

        assertThatThrownBy(() -> catalogoRestClient.descontarStock(items))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("Recurso no encontrado en catálogo");

        assertThatThrownBy(() -> catalogoRestClient.descontarStock(items))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("error plano en texto");

        assertThatThrownBy(() -> catalogoRestClient.descontarStock(items))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("no-json");

        servidorCatalogo.verify();
    }

    @Test
    void catalogoLanzaServicioNoDisponibleEn5xxErrorDeRedOLoadBalancerSinInstancias() {
        servidorCatalogo.expect(requestTo("http://ms-catalogo/api/v1/productos"))
                .andRespond(withServiceUnavailable());
        servidorCatalogo.expect(requestTo("http://ms-catalogo/api/v1/categorias"))
                .andRespond(request -> {
                    throw new ResourceAccessException("Connection refused");
                });
        servidorCatalogo.expect(requestTo("http://ms-catalogo/api/v1/productos/interno/descontar-stock"))
                .andRespond(request -> {
                    throw new IllegalStateException("No instances available for ms-catalogo");
                });

        assertThatThrownBy(() -> catalogoRestClient.listarProductos())
                .isInstanceOf(ServicioNoDisponibleException.class);

        assertThatThrownBy(() -> catalogoRestClient.listarCategorias())
                .isInstanceOf(ServicioNoDisponibleException.class);

        assertThatThrownBy(() -> catalogoRestClient.descontarStock(List.of(new MovimientoStockDTO("GA001", 1))))
                .isInstanceOf(ServicioNoDisponibleException.class);

        servidorCatalogo.verify();
    }

    @Test
    void authResponde200YTraduceErrores4xxY503() {
        servidorAuth.expect(requestTo("http://ms-auth/api/v1/usuarios/interno/fsoto2000%40gmail.com"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"run":"213334441","nombre":"Fernanda","apellidos":"Soto Lagos","correo":"fsoto2000@gmail.com","rol":"CLIENTE","region":"RM","comuna":"Maipú","direccion":"Av. Pajaritos 3020","nacimiento":"2000-05-10"}
                        """, MediaType.APPLICATION_JSON));
        servidorAuth.expect(requestTo("http://ms-auth/api/v1/usuarios/interno/nadie%40gmail.com"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"status\":404,\"error\":\"No encontrado\",\"mensaje\":\"Usuario no encontrado\",\"ruta\":\"/api/v1/usuarios/interno/nadie@gmail.com\"}"));
        servidorAuth.expect(requestTo("http://ms-auth/api/v1/usuarios/interno/vacio%40gmail.com"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));
        servidorAuth.expect(requestTo("http://ms-auth/api/v1/usuarios/interno/conflicto%40gmail.com"))
                .andRespond(withStatus(HttpStatus.CONFLICT)
                        .contentType(MediaType.TEXT_PLAIN)
                        .body("usuario bloqueado"));
        servidorAuth.expect(requestTo("http://ms-auth/api/v1/usuarios/interno/invalido%40gmail.com"))
                .andRespond(withBadRequest().body("no-json"));
        servidorAuth.expect(requestTo("http://ms-auth/api/v1/usuarios/interno/caido%40gmail.com"))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
        servidorAuth.expect(requestTo("http://ms-auth/api/v1/usuarios/interno/red%40gmail.com"))
                .andRespond(request -> {
                    throw new ResourceAccessException("Timeout");
                });
        servidorAuth.expect(requestTo("http://ms-auth/api/v1/usuarios/interno/eureka%40gmail.com"))
                .andRespond(request -> {
                    throw new IllegalStateException("No instances available for ms-auth");
                });

        UsuarioResumenDTO usuario = authRestClient.obtenerPorCorreo("fsoto2000@gmail.com");
        assertThat(usuario.run()).isEqualTo("213334441");
        assertThat(usuario.nombreCompleto()).isEqualTo("Fernanda Soto Lagos");

        assertThatThrownBy(() -> authRestClient.obtenerPorCorreo("nadie@gmail.com"))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("Usuario no encontrado");

        assertThatThrownBy(() -> authRestClient.obtenerPorCorreo("vacio@gmail.com"))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessage("No existe el usuario vacio@gmail.com");

        assertThatThrownBy(() -> authRestClient.obtenerPorCorreo("conflicto@gmail.com"))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("usuario bloqueado");

        assertThatThrownBy(() -> authRestClient.obtenerPorCorreo("invalido@gmail.com"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("no-json");

        assertThatThrownBy(() -> authRestClient.obtenerPorCorreo("caido@gmail.com"))
                .isInstanceOf(ServicioNoDisponibleException.class);

        assertThatThrownBy(() -> authRestClient.obtenerPorCorreo("red@gmail.com"))
                .isInstanceOf(ServicioNoDisponibleException.class);

        assertThatThrownBy(() -> authRestClient.obtenerPorCorreo("eureka@gmail.com"))
                .isInstanceOf(ServicioNoDisponibleException.class);

        servidorAuth.verify();
    }
}
