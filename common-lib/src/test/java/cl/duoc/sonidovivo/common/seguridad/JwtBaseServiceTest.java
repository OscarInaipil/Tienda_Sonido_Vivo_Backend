package cl.duoc.sonidovivo.common.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class JwtBaseServiceTest {

    private static final String SECRETO = "sonido-vivo-clave-secreta-para-tests-2026";
    private static final String OTRO_SECRETO = "otra-clave-secreta-distinta-para-tests-2026";

    private static class JwtTestService extends JwtBaseService {

        JwtTestService(String secreto) {
            super(secreto);
        }

        String emitirToken(String correo, String rol, String tipo, long duracionMs) {
            return construirToken(correo, rol, tipo, duracionMs);
        }
    }

    private final JwtTestService jwtService = new JwtTestService(SECRETO);

    @Test
    void tokenDeAccesoValidoExponeCorreoYRol() {
        String token = jwtService.emitirToken("carla@duoc.cl", "ADMIN", "acceso", 60_000L);

        assertTrue(jwtService.esTokenDeAcceso(token));
        assertFalse(jwtService.esRefreshToken(token));
        assertEquals("carla@duoc.cl", jwtService.obtenerCorreo(token));
        assertEquals("ADMIN", jwtService.obtenerRol(token));
    }

    @Test
    void refreshTokenValidoEsReconocidoSoloComoRefresh() {
        String refresh = jwtService.emitirToken("diego@duoc.cl", "VENDEDOR", "refresh", 60_000L);

        assertTrue(jwtService.esRefreshToken(refresh));
        assertFalse(jwtService.esTokenDeAcceso(refresh));
        assertEquals("diego@duoc.cl", jwtService.obtenerCorreo(refresh));
        assertEquals("VENDEDOR", jwtService.obtenerRol(refresh));
    }

    @Test
    void tokenExpiradoRetornaFalseSinLanzarExcepcion() {
        String expiradoAcceso = jwtService.emitirToken("fernanda@gmail.com", "CLIENTE", "acceso", -5_000L);
        String expiradoRefresh = jwtService.emitirToken("fernanda@gmail.com", "CLIENTE", "refresh", -5_000L);

        assertFalse(jwtService.esTokenDeAcceso(expiradoAcceso));
        assertFalse(jwtService.esRefreshToken(expiradoRefresh));
    }

    @Test
    void tokenAlteradoOFirmadoConOtroSecretoRetornaFalse() {
        String token = jwtService.emitirToken("carla@duoc.cl", "ADMIN", "acceso", 60_000L);
        String alterado = token.substring(0, token.length() - 4) + "abcd";
        JwtTestService otroServicio = new JwtTestService(OTRO_SECRETO);
        String tokenOtroSecreto = otroServicio.emitirToken("carla@duoc.cl", "ADMIN", "acceso", 60_000L);

        assertFalse(jwtService.esTokenDeAcceso(alterado));
        assertFalse(jwtService.esTokenDeAcceso(tokenOtroSecreto));
        assertFalse(jwtService.esRefreshToken(tokenOtroSecreto));
    }

    @Test
    void tokenNuloVacioOMalformadoRetornaFalse() {
        assertFalse(jwtService.esTokenDeAcceso(null));
        assertFalse(jwtService.esTokenDeAcceso(""));
        assertFalse(jwtService.esTokenDeAcceso("   "));
        assertFalse(jwtService.esTokenDeAcceso("no.es.jwt"));
        assertFalse(jwtService.esRefreshToken(null));
        assertFalse(jwtService.esRefreshToken(""));
        assertFalse(jwtService.esRefreshToken("invalido"));
    }
}
