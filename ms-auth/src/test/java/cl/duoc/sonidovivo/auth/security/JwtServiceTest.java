package cl.duoc.sonidovivo.auth.security;

import static org.assertj.core.api.Assertions.assertThat;

import cl.duoc.sonidovivo.auth.model.Rol;
import cl.duoc.sonidovivo.auth.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRETO = "sonido-vivo-clave-secreta-de-prueba-para-jwt-2026";
    private final JwtService jwtService = new JwtService(SECRETO, 30L, 7L);

    private Usuario usuario(String correo, Rol rol) {
        Usuario u = new Usuario();
        u.setCorreo(correo);
        u.setRol(rol);
        return u;
    }

    @Test
    void generarTokenDeAccesoIncluyeRolTipoYExpiracionDe30Minutos() {
        long antes = System.currentTimeMillis();
        String token = jwtService.generarToken(usuario("carla@duoc.cl", Rol.ADMIN));

        assertThat(jwtService.esTokenDeAcceso(token)).isTrue();
        assertThat(jwtService.esRefreshToken(token)).isFalse();
        assertThat(jwtService.obtenerCorreo(token)).isEqualTo("carla@duoc.cl");
        assertThat(jwtService.obtenerRol(token)).isEqualTo("ADMIN");

        Claims claims = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8)))
                .build()
                .parseSignedClaims(token)
                .getPayload();
        long duracionMs = claims.getExpiration().getTime() - claims.getIssuedAt().getTime();
        assertThat(duracionMs).isEqualTo(30L * 60 * 1000);
        assertThat(claims.getExpiration()).isAfter(new Date(antes));
        assertThat(claims.get("tipo", String.class)).isEqualTo("acceso");
    }

    @Test
    void generarRefreshTokenIncluyeRolTipoYExpiracionDe7Dias() {
        String refresh = jwtService.generarRefreshToken(usuario("diego@duoc.cl", Rol.VENDEDOR));

        assertThat(jwtService.esRefreshToken(refresh)).isTrue();
        assertThat(jwtService.esTokenDeAcceso(refresh)).isFalse();
        assertThat(jwtService.obtenerCorreo(refresh)).isEqualTo("diego@duoc.cl");
        assertThat(jwtService.obtenerRol(refresh)).isEqualTo("VENDEDOR");

        Claims claims = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(SECRETO.getBytes(StandardCharsets.UTF_8)))
                .build()
                .parseSignedClaims(refresh)
                .getPayload();
        long duracionMs = claims.getExpiration().getTime() - claims.getIssuedAt().getTime();
        assertThat(duracionMs).isEqualTo(7L * 24 * 60 * 60 * 1000);
        assertThat(claims.get("tipo", String.class)).isEqualTo("refresh");
    }
}
