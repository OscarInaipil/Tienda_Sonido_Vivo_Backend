package cl.duoc.sonidovivo.catalogo.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.sonidovivo.catalogo.dto.CategoriaDTO;
import cl.duoc.sonidovivo.catalogo.dto.ItemStockRespuestaDTO;
import cl.duoc.sonidovivo.catalogo.dto.PaginaDTO;
import cl.duoc.sonidovivo.catalogo.dto.ProductoDTO;
import cl.duoc.sonidovivo.catalogo.repository.ProductoRepository;
import cl.duoc.sonidovivo.catalogo.security.SecurityConfig;
import cl.duoc.sonidovivo.catalogo.service.CategoriaService;
import cl.duoc.sonidovivo.catalogo.service.ProductoService;
import cl.duoc.sonidovivo.common.excepcion.ConflictoException;
import cl.duoc.sonidovivo.common.excepcion.RecursoNoEncontradoException;
import cl.duoc.sonidovivo.common.seguridad.JwtBaseService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({ProductoController.class, ProductoV2Controller.class, CategoriaController.class, EstadoController.class})
@Import(SecurityConfig.class)
class CatalogoSecurityAndControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Value("${app.jwt.secreto}")
    private String secreto;

    @MockitoBean
    private ProductoService productoService;

    @MockitoBean
    private CategoriaService categoriaService;

    @MockitoBean
    private ProductoRepository productoRepository;

    private static class JwtEmisorPrueba extends JwtBaseService {

        JwtEmisorPrueba(String secreto) {
            super(secreto);
        }

        String emitirAcceso(String correo, String rol) {
            return construirToken(correo, rol, "acceso", 60_000L);
        }
    }

    private String tokenDe(String correo, String rol) {
        return new JwtEmisorPrueba(secreto).emitirAcceso(correo, rol);
    }

    @Test
    void rutasPublicasDeCatalogoYEstadoResponden200SinToken() throws Exception {
        ProductoDTO prod = new ProductoDTO("GA001", "Guitarra", "Yamaha", "F310", "desc",
                129990, 8, 3, 0, "/img/ga.jpg", "Guitarras Acústicas", 1L);
        when(productoService.listar(null, null)).thenReturn(List.of(prod));
        when(productoService.listarPaginado(0, 10, null, null))
                .thenReturn(new PaginaDTO<>(List.of(prod), 0, 1, 1L));
        when(categoriaService.listar()).thenReturn(List.of(new CategoriaDTO(1L, "Guitarras Acústicas", 5)));
        when(productoRepository.count()).thenReturn(51L);

        mockMvc.perform(get("/api/v1/productos")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v2/productos")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/categorias")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/estado"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ok"))
                .andExpect(jsonPath("$.productosEnBaseDeDatos").value(51));
    }

    @Test
    void criticosPermiteAdminYVendedorYRechazaClienteOSinToken() throws Exception {
        when(productoService.criticos()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/productos/criticos"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/v1/productos/criticos")
                        .header("Authorization", "Bearer " + tokenDe("cliente@gmail.com", "CLIENTE")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/v1/productos/criticos")
                        .header("Authorization", "Bearer " + tokenDe("vendedor@duoc.cl", "VENDEDOR")))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/productos/criticos")
                        .header("Authorization", "Bearer " + tokenDe("admin@duoc.cl", "ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void escrituraDeProductosYCategoriasRequiereAdmin() throws Exception {
        ProductoDTO creado = new ProductoDTO("GE099", "Guitarra", "Squier", "Affinity", "desc",
                249990, 5, 3, 0, "/img/ge.jpg", "Guitarras Eléctricas", 2L);
        when(productoService.crear(any(ProductoDTO.class))).thenReturn(creado);
        when(categoriaService.crear(any(CategoriaDTO.class))).thenReturn(new CategoriaDTO(11L, "Sintetizadores", 0));
        doNothing().when(productoService).eliminar("GE099");

        String productoJson = """
                {"codigo":"GE099","nombre":"Guitarra","precio":249990,"stock":5,"categoria":"Guitarras Eléctricas"}
                """;
        String categoriaJson = """
                {"nombre":"Sintetizadores"}
                """;

        mockMvc.perform(post("/api/v1/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoJson))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/productos")
                        .header("Authorization", "Bearer " + tokenDe("vendedor@duoc.cl", "VENDEDOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoJson))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/categorias")
                        .header("Authorization", "Bearer " + tokenDe("cliente@gmail.com", "CLIENTE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(categoriaJson))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/productos")
                        .header("Authorization", "Bearer " + tokenDe("admin@duoc.cl", "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value("GE099"));

        mockMvc.perform(post("/api/v1/categorias")
                        .header("Authorization", "Bearer " + tokenDe("admin@duoc.cl", "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(categoriaJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("Sintetizadores"));

        mockMvc.perform(delete("/api/v1/productos/GE099")
                        .header("Authorization", "Bearer " + tokenDe("admin@duoc.cl", "ADMIN")))
                .andExpect(status().isNoContent());
    }

    @Test
    void endpointsInternosDeStockResponden200YErroresDeValidacionYNegocio() throws Exception {
        List<ItemStockRespuestaDTO> respuesta = List.of(
                new ItemStockRespuestaDTO("GE001", "Strat", "Guitarras Eléctricas", 212490, 2, 3));
        when(productoService.descontarStock(anyList())).thenReturn(respuesta);
        when(productoService.restaurarStock(anyList())).thenReturn(respuesta);

        mockMvc.perform(post("/api/v1/productos/interno/descontar-stock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"codigo\":\"GE001\",\"cantidad\":2}]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("GE001"))
                .andExpect(jsonPath("$[0].precioUnitario").value(212490))
                .andExpect(jsonPath("$[0].stockRestante").value(3));

        mockMvc.perform(post("/api/v1/productos/interno/restaurar-stock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"codigo\":\"GE001\",\"cantidad\":2}]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].stockRestante").value(3));

        mockMvc.perform(post("/api/v1/productos/interno/descontar-stock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"codigo\":\"\",\"cantidad\":0}]"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Datos inválidos"))
                .andExpect(jsonPath("$.mensaje").isNotEmpty());

        doThrow(new RecursoNoEncontradoException("No existe el producto XX999"))
                .when(productoService).descontarStock(anyList());
        mockMvc.perform(post("/api/v1/productos/interno/descontar-stock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"codigo\":\"XX999\",\"cantidad\":1}]"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        doThrow(new ConflictoException("Stock insuficiente para GE001: quedan 1"))
                .when(productoService).descontarStock(anyList());
        mockMvc.perform(post("/api/v1/productos/interno/descontar-stock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[{\"codigo\":\"GE001\",\"cantidad\":5}]"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void actualizarProductoYRutasInternasNoPermitidasRespetanSeguridad() throws Exception {
        ProductoDTO actualizado = new ProductoDTO("GE099", "Guitarra Editada", "Squier", "Affinity", "desc",
                259990, 6, 3, 0, "/img/ge.jpg", "Guitarras Eléctricas", 2L);
        when(productoService.actualizar(eq("GE099"), any(ProductoDTO.class))).thenReturn(actualizado);

        String productoJson = """
                {"codigo":"GE099","nombre":"Guitarra Editada","precio":259990,"stock":6,"categoria":"Guitarras Eléctricas"}
                """;

        mockMvc.perform(put("/api/v1/productos/GE099")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoJson))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(put("/api/v1/productos/GE099")
                        .header("Authorization", "Bearer " + tokenDe("vendedor@duoc.cl", "VENDEDOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoJson))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(put("/api/v1/productos/GE099")
                        .header("Authorization", "Bearer " + tokenDe("cliente@gmail.com", "CLIENTE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoJson))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(put("/api/v1/productos/GE099")
                        .header("Authorization", "Bearer " + tokenDe("admin@duoc.cl", "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Guitarra Editada"));

        mockMvc.perform(put("/api/v1/productos/interno")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoJson))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(put("/api/v1/productos/interno")
                        .header("Authorization", "Bearer " + tokenDe("cliente@gmail.com", "CLIENTE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoJson))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(delete("/api/v1/productos/interno"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(delete("/api/v1/productos/interno")
                        .header("Authorization", "Bearer " + tokenDe("vendedor@duoc.cl", "VENDEDOR")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/v1/productos/interno/descontar-stock"))
                .andExpect(status().isMethodNotAllowed());
    }
}
