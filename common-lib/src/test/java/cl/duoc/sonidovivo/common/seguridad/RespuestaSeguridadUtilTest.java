package cl.duoc.sonidovivo.common.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

class RespuestaSeguridadUtilTest {

    @Test
    void escribirErrorGeneraJsonUtf8ConEstructuraExacta() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        RespuestaSeguridadUtil.escribirError(
                response,
                401,
                "No autorizado",
                "Debe iniciar sesión para acceder",
                "/api/v1/usuarios/me"
        );

        assertEquals(401, response.getStatus());
        assertTrue(response.getContentType().startsWith("application/json"));
        assertEquals("UTF-8", response.getCharacterEncoding());
        assertEquals(
                "{\"status\":401,\"error\":\"No autorizado\",\"mensaje\":\"Debe iniciar sesión para acceder\",\"ruta\":\"/api/v1/usuarios/me\"}",
                response.getContentAsString()
        );
    }

    @Test
    void escribirErrorEscapaComillasYBackslashYManejaRutaNula() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        RespuestaSeguridadUtil.escribirError(
                response,
                403,
                "Prohibido \"A\\B\"",
                "Acceso \"denegado\" en C:\\ruta",
                null
        );

        assertEquals(403, response.getStatus());
        assertEquals("UTF-8", response.getCharacterEncoding());
        assertEquals(
                "{\"status\":403,\"error\":\"Prohibido \\\"A\\\\B\\\"\",\"mensaje\":\"Acceso \\\"denegado\\\" en C:\\\\ruta\",\"ruta\":\"\"}",
                response.getContentAsString()
        );
    }

    @Test
    void escribirErrorEscapaSaltosDeLineaRetornosYTabulaciones() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        RespuestaSeguridadUtil.escribirError(
                response,
                401,
                "Error\tUno",
                "Linea 1\nLinea 2\rLinea 3",
                "/api/v1/test\tpath"
        );

        assertEquals(401, response.getStatus());
        assertEquals(
                "{\"status\":401,\"error\":\"Error\\tUno\",\"mensaje\":\"Linea 1\\nLinea 2\\rLinea 3\",\"ruta\":\"/api/v1/test\\tpath\"}",
                response.getContentAsString()
        );
    }
}
