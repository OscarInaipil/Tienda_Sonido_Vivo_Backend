package cl.duoc.sonidovivo.common.seguridad;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public abstract class JwtFiltroBase extends OncePerRequestFilter {

    protected final JwtBaseService jwtService;

    protected JwtFiltroBase(JwtBaseService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            if (jwtService.esTokenDeAcceso(token)) {
                String correo = jwtService.obtenerCorreo(token);
                String rol = jwtService.obtenerRol(token);
                if (correo != null && !correo.isBlank()) {
                    Authentication auth = crearAutenticacion(correo, rol);
                    if (auth != null) {
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    } else {
                        SecurityContextHolder.clearContext();
                    }
                } else {
                    SecurityContextHolder.clearContext();
                }
            }
        }

        filterChain.doFilter(request, response);
    }

    protected abstract Authentication crearAutenticacion(String correo, String rol);
}
