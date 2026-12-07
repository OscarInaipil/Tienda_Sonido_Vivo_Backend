package cl.duoc.sonidovivo.auth.controller;

import static org.mockito.ArgumentMatchers.any;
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

import cl.duoc.sonidovivo.auth.dto.UsuarioDTO;
import cl.duoc.sonidovivo.auth.dto.UsuarioFormDTO;
import cl.duoc.sonidovivo.auth.model.Rol;
import cl.duoc.sonidovivo.auth.model.Usuario;
import cl.duoc.sonidovivo.auth.security.JwtService;
import cl.duoc.sonidovivo.auth.security.SecurityConfig;
import cl.duoc.sonidovivo.auth.security.UsuarioDetailsService;
import cl.duoc.sonidovivo.auth.service.UsuarioService;
import cl.duoc.sonidovivo.common.excepcion.ConflictoException;
import cl.duoc.sonidovivo.common.excepcion.RecursoNoEncontradoException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(UsuarioController.class)
@Import({SecurityConfig.class, JwtService.class})
class UsuarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private UsuarioService usuarioService;

    @MockitoBean
    private UsuarioDetailsService usuarioDetailsService;

    private final UsuarioDTO fernanda = new UsuarioDTO("213334441", "Fernanda", "Soto Lagos", "fsoto2000@gmail.com",
            "CLIENTE", "Región Metropolitana", "Ñuñoa", "Irarrázaval 1200", null);

    private String tokenDe(String correo, Rol rol) {
        Usuario usuario = new Usuario();
        usuario.setCorreo(correo);
        usuario.setRol(rol);
        when(usuarioDetailsService.loadUserByUsername(correo))
                .thenReturn(User.withUsername(correo).password("x").roles(rol.name()).build());
        return jwtService.generarToken(usuario);
    }

    @Test
    void clienteAutenticadoPuedeActualizarSuPerfil() throws Exception {
        String token = tokenDe("fsoto2000@gmail.com", Rol.CLIENTE);
        when(usuarioService.actualizarPerfil(eq("fsoto2000@gmail.com"), any(UsuarioFormDTO.class)))
                .thenReturn(fernanda);

        String json = """
                {
                  "nombre": "Fernanda",
                  "apellidos": "Soto Lagos",
                  "correo": "fsoto2000@gmail.com"
                }
                """;

        mockMvc.perform(put("/api/v1/usuarios/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("fsoto2000@gmail.com"));
    }

    @Test
    void obtenerInternoEsAccesibleSinTokenYResponde404SiNoExiste() throws Exception {
        when(usuarioService.obtenerPorCorreo("fsoto2000@gmail.com")).thenReturn(fernanda);

        mockMvc.perform(get("/api/v1/usuarios/interno/fsoto2000@gmail.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.run").value("213334441"));

        when(usuarioService.obtenerPorCorreo("desconocido@gmail.com"))
                .thenThrow(new RecursoNoEncontradoException("No existe un usuario con el correo desconocido@gmail.com"));

        mockMvc.perform(get("/api/v1/usuarios/interno/desconocido@gmail.com"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("No encontrado"))
                .andExpect(jsonPath("$.ruta").value("/api/v1/usuarios/interno/desconocido@gmail.com"));
    }

    @Test
    void eliminarUsuarioSoloParaAdminYControlaAutoEliminacion() throws Exception {
        String tokenAdmin = tokenDe("c.pizarro@duoc.cl", Rol.ADMIN);
        String tokenCliente = tokenDe("fsoto2000@gmail.com", Rol.CLIENTE);
        String tokenVendedor = tokenDe("d.rojas@duoc.cl", Rol.VENDEDOR);

        doNothing().when(usuarioService).eliminar("213334441", "c.pizarro@duoc.cl");

        mockMvc.perform(delete("/api/v1/usuarios/213334441")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/v1/usuarios/213334441")
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(delete("/api/v1/usuarios/213334441")
                        .header("Authorization", "Bearer " + tokenVendedor))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        doThrow(new ConflictoException("No puede eliminar su propia cuenta"))
                .when(usuarioService).eliminar("190110222", "c.pizarro@duoc.cl");

        mockMvc.perform(delete("/api/v1/usuarios/190110222")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflicto"))
                .andExpect(jsonPath("$.mensaje").value("No puede eliminar su propia cuenta"));
    }

    @Test
    void globalExceptionHandlerResponde400EnValidacionDeMe() throws Exception {
        String token = tokenDe("fsoto2000@gmail.com", Rol.CLIENTE);

        mockMvc.perform(put("/api/v1/usuarios/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"\",\"apellidos\":\"\",\"correo\":\"no-es-correo\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Datos inválidos"))
                .andExpect(jsonPath("$.ruta").value("/api/v1/usuarios/me"));
    }

    @Test
    void rutaBaseInternoSinCorreoResponde401SinTokenEnGetPutYDelete() throws Exception {
        String json = """
                {
                  "nombre": "Test",
                  "apellidos": "Test",
                  "correo": "test@gmail.com"
                }
                """;

        mockMvc.perform(get("/api/v1/usuarios/interno"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(put("/api/v1/usuarios/interno")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        mockMvc.perform(delete("/api/v1/usuarios/interno"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void crudUsuariosPorRunRespetaMatrizDeRoles() throws Exception {
        String tokenAdmin = tokenDe("c.pizarro@duoc.cl", Rol.ADMIN);
        String tokenCliente = tokenDe("fsoto2000@gmail.com", Rol.CLIENTE);
        String tokenVendedor = tokenDe("d.rojas@duoc.cl", Rol.VENDEDOR);

        when(usuarioService.obtener("213334441")).thenReturn(fernanda);
        when(usuarioService.crear(any(UsuarioFormDTO.class))).thenReturn(fernanda);
        when(usuarioService.actualizar(eq("213334441"), any(UsuarioFormDTO.class))).thenReturn(fernanda);

        String json = """
                {
                  "run": "21333444-1",
                  "nombre": "Fernanda",
                  "apellidos": "Soto Lagos",
                  "correo": "fsoto2000@gmail.com",
                  "password": "clave123"
                }
                """;

        mockMvc.perform(get("/api/v1/usuarios/213334441"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/usuarios/213334441")
                        .header("Authorization", "Bearer " + tokenCliente))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/usuarios/213334441")
                        .header("Authorization", "Bearer " + tokenVendedor))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/usuarios/213334441")
                        .header("Authorization", "Bearer " + tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.run").value("213334441"));

        mockMvc.perform(post("/api/v1/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/usuarios")
                        .header("Authorization", "Bearer " + tokenCliente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/usuarios")
                        .header("Authorization", "Bearer " + tokenVendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/usuarios")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.run").value("213334441"));

        mockMvc.perform(put("/api/v1/usuarios/213334441")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/v1/usuarios/213334441")
                        .header("Authorization", "Bearer " + tokenCliente)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/usuarios/213334441")
                        .header("Authorization", "Bearer " + tokenVendedor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/usuarios/213334441")
                        .header("Authorization", "Bearer " + tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.run").value("213334441"));
    }
}
