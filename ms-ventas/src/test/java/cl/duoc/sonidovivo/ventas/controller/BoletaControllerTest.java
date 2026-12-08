package cl.duoc.sonidovivo.ventas.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.sonidovivo.common.excepcion.ConflictoException;
import cl.duoc.sonidovivo.common.excepcion.RecursoNoEncontradoException;
import cl.duoc.sonidovivo.common.excepcion.ServicioNoDisponibleException;
import cl.duoc.sonidovivo.common.seguridad.JwtBaseService;
import cl.duoc.sonidovivo.ventas.dto.BoletaDTO;
import cl.duoc.sonidovivo.ventas.dto.CompraDTO;
import cl.duoc.sonidovivo.ventas.security.SecurityConfig;
import cl.duoc.sonidovivo.ventas.service.BoletaService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BoletaController.class)
@Import(SecurityConfig.class)
class BoletaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Value("${app.jwt.secreto}")
    private String secreto;

    @MockitoBean
    private BoletaService boletaService;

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

    private BoletaDTO boletaEjemplo(Long numero, String estado, String correo) {
        return new BoletaDTO(
                numero, LocalDateTime.now(), estado,
                "12345678-5", "Juan Pérez", correo,
                null, 100000, 0, 0, 100000,
                "Av. Pajaritos 100", "", "RM", "Maipú", "",
                List.of()
        );
    }

    @Test
    void listarDevuelveBoletasParaAdminOVendedorYRechazaClienteOSinToken() throws Exception {
        BoletaDTO boleta = boletaEjemplo(1L, "PAGADA", "juan@duoc.cl");
        when(boletaService.listar()).thenReturn(List.of(boleta));

        mockMvc.perform(get("/api/v1/boletas"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(get("/api/v1/boletas")
                        .header("Authorization", "Bearer " + tokenDe("juan@duoc.cl", "CLIENTE")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/v1/boletas")
                        .header("Authorization", "Bearer " + tokenDe("vendedor@duoc.cl", "VENDEDOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numero").value(1))
                .andExpect(jsonPath("$[0].clienteCorreo").value("juan@duoc.cl"))
                .andExpect(jsonPath("$[0].total").value(100000));

        mockMvc.perform(get("/api/v1/boletas")
                        .header("Authorization", "Bearer " + tokenDe("admin@duoc.cl", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numero").value(1));
    }

    @Test
    void obtenerPorNumeroDevuelveBoletaYControlaAcceso() throws Exception {
        BoletaDTO boleta = boletaEjemplo(1L, "PAGADA", "juan@duoc.cl");
        when(boletaService.obtener(1L, "juan@duoc.cl")).thenReturn(boleta);
        when(boletaService.obtener(2L, "juan@duoc.cl"))
                .thenThrow(new AccessDeniedException("No tiene permisos para ver esta boleta"));

        mockMvc.perform(get("/api/v1/boletas/1"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/boletas/1")
                        .header("Authorization", "Bearer " + tokenDe("juan@duoc.cl", "CLIENTE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numero").value(1))
                .andExpect(jsonPath("$.estado").value("PAGADA"));

        mockMvc.perform(get("/api/v1/boletas/2")
                        .header("Authorization", "Bearer " + tokenDe("juan@duoc.cl", "CLIENTE")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void misComprasSoloPermiteCliente() throws Exception {
        when(boletaService.misCompras("juan@duoc.cl"))
                .thenReturn(List.of(boletaEjemplo(1L, "PAGADA", "juan@duoc.cl")));

        mockMvc.perform(get("/api/v1/boletas/mis-compras"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/v1/boletas/mis-compras")
                        .header("Authorization", "Bearer " + tokenDe("admin@duoc.cl", "ADMIN")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/boletas/mis-compras")
                        .header("Authorization", "Bearer " + tokenDe("juan@duoc.cl", "CLIENTE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].clienteCorreo").value("juan@duoc.cl"));
    }

    @Test
    void crearCompraValidaEntradaYResponde201Y503SiCaeServicio() throws Exception {
        String compraJson = """
                {
                  "items": [{"codigo": "GA001", "cantidad": 1}],
                  "cupon": "SONIDOVIVO10",
                  "direccion": {"calle": "Av. Pajaritos 100", "depto": "", "region": "RM", "comuna": "Maipú", "indicaciones": ""}
                }
                """;
        when(boletaService.crearCompra(eq("juan@duoc.cl"), any(CompraDTO.class)))
                .thenReturn(boletaEjemplo(10L, "PAGADA", "juan@duoc.cl"));

        mockMvc.perform(post("/api/v1/boletas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(compraJson))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/boletas")
                        .header("Authorization", "Bearer " + tokenDe("juan@duoc.cl", "CLIENTE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(compraJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numero").value(10));

        mockMvc.perform(post("/api/v1/boletas")
                        .header("Authorization", "Bearer " + tokenDe("vendedor@duoc.cl", "VENDEDOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[],\"direccion\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        when(boletaService.crearCompra(eq("juan@duoc.cl"), any(CompraDTO.class)))
                .thenThrow(new ServicioNoDisponibleException("El servicio de catálogo no está disponible en este momento"));

        mockMvc.perform(post("/api/v1/boletas")
                        .header("Authorization", "Bearer " + tokenDe("juan@duoc.cl", "CLIENTE"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(compraJson))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.error").value("Servicio no disponible"))
                .andExpect(jsonPath("$.mensaje").value("El servicio de catálogo no está disponible en este momento"))
                .andExpect(jsonPath("$.ruta").value("/api/v1/boletas"));
    }

    @Test
    void cambiarEstadoYAnularRequierenAdminYTraducenErrores() throws Exception {
        when(boletaService.cambiarEstado(1L, "ENVIADA")).thenReturn(boletaEjemplo(1L, "ENVIADA", "juan@duoc.cl"));
        when(boletaService.anular(1L)).thenReturn(boletaEjemplo(1L, "ANULADA", "juan@duoc.cl"));
        when(boletaService.anular(99L)).thenThrow(new RecursoNoEncontradoException("No existe la boleta 99"));
        when(boletaService.cambiarEstado(5L, "ENVIADA"))
                .thenThrow(new ConflictoException("La boleta 5 ya fue entregada y no se puede modificar"));

        mockMvc.perform(put("/api/v1/boletas/1/estado")
                        .header("Authorization", "Bearer " + tokenDe("vendedor@duoc.cl", "VENDEDOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"ENVIADA\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/v1/boletas/1/estado")
                        .header("Authorization", "Bearer " + tokenDe("admin@duoc.cl", "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"ENVIADA\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ENVIADA"));

        mockMvc.perform(put("/api/v1/boletas/5/estado")
                        .header("Authorization", "Bearer " + tokenDe("admin@duoc.cl", "ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"estado\":\"ENVIADA\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mockMvc.perform(delete("/api/v1/boletas/1")
                        .header("Authorization", "Bearer " + tokenDe("cliente@duoc.cl", "CLIENTE")))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/boletas/1")
                        .header("Authorization", "Bearer " + tokenDe("admin@duoc.cl", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("ANULADA"));

        mockMvc.perform(delete("/api/v1/boletas/99")
                        .header("Authorization", "Bearer " + tokenDe("admin@duoc.cl", "ADMIN")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
