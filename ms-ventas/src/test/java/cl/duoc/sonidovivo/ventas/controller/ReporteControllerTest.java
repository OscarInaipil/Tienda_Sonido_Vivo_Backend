package cl.duoc.sonidovivo.ventas.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.sonidovivo.common.excepcion.ServicioNoDisponibleException;
import cl.duoc.sonidovivo.common.seguridad.JwtBaseService;
import cl.duoc.sonidovivo.ventas.dto.ResumenDTO;
import cl.duoc.sonidovivo.ventas.security.SecurityConfig;
import cl.duoc.sonidovivo.ventas.service.ReporteService;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ReporteController.class)
@Import(SecurityConfig.class)
class ReporteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Value("${app.jwt.secreto}")
    private String secreto;

    @MockitoBean
    private ReporteService reporteService;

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
    void resumenDevuelveDatosDeVentasParaAdmin() throws Exception {
        when(reporteService.generarResumen()).thenReturn(new ResumenDTO(
                1000000L,
                2L,
                500000L,
                Map.of("Guitarras", 1000000L),
                List.of(new ResumenDTO.ProductoVendido("Fender Stratocaster", 2L)),
                List.of(new ResumenDTO.InventarioCategoria("Guitarras", 1, 5, 2500000L))
        ));

        mockMvc.perform(get("/api/v1/reportes")
                        .header("Authorization", "Bearer " + tokenDe("admin@duoc.cl", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalVentas").value(1000000))
                .andExpect(jsonPath("$.comprasPagadas").value(2))
                .andExpect(jsonPath("$.ticketPromedio").value(500000))
                .andExpect(jsonPath("$.ventasPorCategoria.Guitarras").value(1000000))
                .andExpect(jsonPath("$.masVendidos[0].nombre").value("Fender Stratocaster"))
                .andExpect(jsonPath("$.inventario[0].categoria").value("Guitarras"));
    }

    @Test
    void resumenRechazaSinTokenOConRolNoAdmin() throws Exception {
        mockMvc.perform(get("/api/v1/reportes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/v1/reportes")
                        .header("Authorization", "Bearer " + tokenDe("cliente@gmail.com", "CLIENTE")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/v1/reportes")
                        .header("Authorization", "Bearer " + tokenDe("vendedor@duoc.cl", "VENDEDOR")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void resumenResponde503CuandoCatalogoNoEstaDisponible() throws Exception {
        when(reporteService.generarResumen())
                .thenThrow(new ServicioNoDisponibleException("El servicio de catálogo no está disponible en este momento"));

        mockMvc.perform(get("/api/v1/reportes")
                        .header("Authorization", "Bearer " + tokenDe("admin@duoc.cl", "ADMIN")))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.error").value("Servicio no disponible"))
                .andExpect(jsonPath("$.mensaje").value("El servicio de catálogo no está disponible en este momento"))
                .andExpect(jsonPath("$.ruta").value("/api/v1/reportes"));
    }
}
