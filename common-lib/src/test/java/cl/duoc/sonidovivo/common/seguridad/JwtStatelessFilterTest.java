package cl.duoc.sonidovivo.common.seguridad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

class JwtStatelessFilterTest {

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

    private JwtTestService jwtService;
    private JwtStatelessFilter filtro;

    @BeforeEach
    void configurar() {
        SecurityContextHolder.clearContext();
        jwtService = new JwtTestService(SECRETO);
        filtro = new JwtStatelessFilter(jwtService);
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void tokenDeAccesoValidoEstableceAutenticacionYContinuaCadena() throws Exception {
        String token = jwtService.emitirToken("carla@duoc.cl", "ADMIN", "acceso", 60_000L);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filtro.doFilter(request, response, chain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertEquals("carla@duoc.cl", auth.getPrincipal());
        assertTrue(auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")));
        verify(chain).doFilter(request, response);
    }

    @Test
    void refreshTokenNoAutenticaYContinuaCadena() throws Exception {
        String refresh = jwtService.emitirToken("carla@duoc.cl", "ADMIN", "refresh", 60_000L);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + refresh);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filtro.doFilter(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(chain).doFilter(request, response);
    }

    @Test
    void tokenInvalidoNoAutenticaYContinuaCadena() throws Exception {
        JwtTestService otro = new JwtTestService(OTRO_SECRETO);
        String tokenOtroSecreto = otro.emitirToken("carla@duoc.cl", "ADMIN", "acceso", 60_000L);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + tokenOtroSecreto);
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filtro.doFilter(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(chain).doFilter(request, response);
    }

    @Test
    void sinHeaderONoBearerDejaContextoSinAutenticarYContinuaCadena() throws Exception {
        MockHttpServletRequest sinHeader = new MockHttpServletRequest();
        MockHttpServletResponse response1 = new MockHttpServletResponse();
        FilterChain chain1 = mock(FilterChain.class);

        filtro.doFilter(sinHeader, response1, chain1);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(chain1).doFilter(sinHeader, response1);

        MockHttpServletRequest headerBasico = new MockHttpServletRequest();
        headerBasico.addHeader("Authorization", "Basic dXNlcjpwYXNz");
        MockHttpServletResponse response2 = new MockHttpServletResponse();
        FilterChain chain2 = mock(FilterChain.class);

        filtro.doFilter(headerBasico, response2, chain2);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(chain2).doFilter(headerBasico, response2);
    }

    @Test
    void claimsEnBlancoLimpianContextoYContinuanCadena() throws Exception {
        String tokenSinCorreo = jwtService.emitirToken("   ", "ADMIN", "acceso", 60_000L);
        String tokenSinRol = jwtService.emitirToken("fernanda@gmail.com", " ", "acceso", 60_000L);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("previo", null));
        MockHttpServletRequest req1 = new MockHttpServletRequest();
        req1.addHeader("Authorization", "Bearer " + tokenSinCorreo);
        MockHttpServletResponse res1 = new MockHttpServletResponse();
        FilterChain chain1 = mock(FilterChain.class);

        filtro.doFilter(req1, res1, chain1);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(chain1).doFilter(req1, res1);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("previo", null));
        MockHttpServletRequest req2 = new MockHttpServletRequest();
        req2.addHeader("Authorization", "Bearer " + tokenSinRol);
        MockHttpServletResponse res2 = new MockHttpServletResponse();
        FilterChain chain2 = mock(FilterChain.class);

        filtro.doFilter(req2, res2, chain2);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(chain2).doFilter(req2, res2);
    }
}
