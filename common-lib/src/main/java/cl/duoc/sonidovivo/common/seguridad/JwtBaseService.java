package cl.duoc.sonidovivo.common.seguridad;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;

public class JwtBaseService {

    protected final SecretKey clave;

    public JwtBaseService(String secreto) {
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
    }

    public String obtenerCorreo(String token) {
        return leerClaims(token).getSubject();
    }

    public String obtenerRol(String token) {
        return leerClaims(token).get("rol", String.class);
    }

    public boolean esTokenDeAcceso(String token) {
        return tieneTipo(token, "acceso");
    }

    public boolean esRefreshToken(String token) {
        return tieneTipo(token, "refresh");
    }

    protected String construirToken(String correo, String rol, String tipo, long duracionMs) {
        Date ahora = new Date();
        Date vence = new Date(ahora.getTime() + duracionMs);
        return Jwts.builder()
                .subject(correo)
                .claim("rol", rol)
                .claim("tipo", tipo)
                .issuedAt(ahora)
                .expiration(vence)
                .signWith(clave)
                .compact();
    }

    protected boolean tieneTipo(String token, String tipo) {
        if (token == null || token.isBlank()) {
            return false;
        }
        try {
            Claims claims = leerClaims(token);
            return tipo.equals(claims.get("tipo", String.class));
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    protected Claims leerClaims(String token) {
        return Jwts.parser()
                .verifyWith(clave)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
