package cl.duoc.sonidovivo.common.seguridad;

import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

public class JwtStatelessFilter extends JwtFiltroBase {

    public JwtStatelessFilter(JwtBaseService jwtService) {
        super(jwtService);
    }

    @Override
    protected Authentication crearAutenticacion(String correo, String rol) {
        if (correo == null || correo.isBlank() || rol == null || rol.isBlank()) {
            return null;
        }
        return new UsernamePasswordAuthenticationToken(
                correo,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + rol))
        );
    }
}
