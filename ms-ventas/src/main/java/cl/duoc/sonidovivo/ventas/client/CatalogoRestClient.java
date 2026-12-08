package cl.duoc.sonidovivo.ventas.client;

import cl.duoc.sonidovivo.common.excepcion.ConflictoException;
import cl.duoc.sonidovivo.common.excepcion.ErrorRespuesta;
import cl.duoc.sonidovivo.common.excepcion.RecursoNoEncontradoException;
import cl.duoc.sonidovivo.common.excepcion.ServicioNoDisponibleException;
import cl.duoc.sonidovivo.ventas.dto.CategoriaCatalogoDTO;
import cl.duoc.sonidovivo.ventas.dto.ItemStockRespuestaDTO;
import cl.duoc.sonidovivo.ventas.dto.MovimientoStockDTO;
import cl.duoc.sonidovivo.ventas.dto.ProductoCatalogoDTO;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class CatalogoRestClient implements CatalogoCliente {

    private final RestClient restClient;

    public CatalogoRestClient(@Qualifier("loadBalancedRestClientBuilder") RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.clone().baseUrl("http://ms-catalogo").build();
    }

    @Override
    public List<ItemStockRespuestaDTO> descontarStock(List<MovimientoStockDTO> items) {
        return moverStock("/api/v1/productos/interno/descontar-stock", items);
    }

    @Override
    public List<ItemStockRespuestaDTO> restaurarStock(List<MovimientoStockDTO> items) {
        return moverStock("/api/v1/productos/interno/restaurar-stock", items);
    }

    @Override
    public List<ProductoCatalogoDTO> listarProductos() {
        try {
            List<ProductoCatalogoDTO> productos = restClient.get()
                    .uri("/api/v1/productos")
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return productos != null ? productos : List.of();
        } catch (HttpClientErrorException ex) {
            throw traducirErrorCliente(ex);
        } catch (RestClientException | IllegalStateException ex) {
            throw new ServicioNoDisponibleException("El servicio de catálogo no está disponible en este momento");
        }
    }

    @Override
    public List<CategoriaCatalogoDTO> listarCategorias() {
        try {
            List<CategoriaCatalogoDTO> categorias = restClient.get()
                    .uri("/api/v1/categorias")
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return categorias != null ? categorias : List.of();
        } catch (HttpClientErrorException ex) {
            throw traducirErrorCliente(ex);
        } catch (RestClientException | IllegalStateException ex) {
            throw new ServicioNoDisponibleException("El servicio de catálogo no está disponible en este momento");
        }
    }

    private List<ItemStockRespuestaDTO> moverStock(String ruta, List<MovimientoStockDTO> items) {
        try {
            List<ItemStockRespuestaDTO> respuesta = restClient.post()
                    .uri(ruta)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(items)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            return respuesta != null ? respuesta : List.of();
        } catch (HttpClientErrorException ex) {
            throw traducirErrorCliente(ex);
        } catch (RestClientException | IllegalStateException ex) {
            throw new ServicioNoDisponibleException("El servicio de catálogo no está disponible en este momento");
        }
    }

    private RuntimeException traducirErrorCliente(HttpClientErrorException ex) {
        int status = ex.getStatusCode().value();
        if (status == 404) {
            return new RecursoNoEncontradoException(extraerMensaje(ex, "Recurso no encontrado en catálogo"));
        }
        if (status == 409) {
            return new ConflictoException(extraerMensaje(ex, "Conflicto de stock en catálogo"));
        }
        return new IllegalArgumentException(extraerMensaje(ex, "Solicitud inválida hacia catálogo"));
    }

    private String extraerMensaje(HttpClientErrorException ex, String porDefecto) {
        try {
            ErrorRespuesta error = ex.getResponseBodyAs(ErrorRespuesta.class);
            if (error != null && error.mensaje() != null && !error.mensaje().isBlank()) {
                return error.mensaje();
            }
        } catch (RuntimeException ignored) {
        }
        String cuerpo = ex.getResponseBodyAsString();
        if (cuerpo != null && !cuerpo.isBlank()) {
            return cuerpo;
        }
        return porDefecto;
    }
}
