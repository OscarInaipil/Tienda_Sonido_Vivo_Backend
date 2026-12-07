package cl.duoc.sonidovivo.auth.security;

import cl.duoc.sonidovivo.common.seguridad.JwtBaseService;
import cl.duoc.sonidovivo.common.seguridad.JwtFiltroBase;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

public class JwtAuthFilter extends JwtFiltroBase {

    private final UserDetailsService userDetailsService;

    public JwtAuthFilter(JwtBaseService jwtService, UserDetailsService userDetailsService) {
        super(jwtService);
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected Authentication crearAutenticacion(String correo, String rol) {
        try {
            UserDetails usuario = userDetailsService.loadUserByUsername(correo);
            return new UsernamePasswordAuthenticationToken(usuario, null, usuario.getAuthorities());
        } catch (UsernameNotFoundException e) {
            return null;
        }
    }
}
