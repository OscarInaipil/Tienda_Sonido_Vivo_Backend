package cl.duoc.sonidovivo.auth.security;

import cl.duoc.sonidovivo.auth.model.Usuario;
import cl.duoc.sonidovivo.common.seguridad.JwtBaseService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService extends JwtBaseService {

    private final long minutosAcceso;
    private final long diasRefresh;

    public JwtService(@Value("${app.jwt.secreto}") String secreto,
                      @Value("${app.jwt.minutos-acceso}") long minutosAcceso,
                      @Value("${app.jwt.dias-refresh}") long diasRefresh) {
        super(secreto);
        this.minutosAcceso = minutosAcceso;
        this.diasRefresh = diasRefresh;
    }

    public String generarToken(Usuario usuario) {
        long duracion = minutosAcceso * 60 * 1000;
        return construirToken(usuario.getCorreo(), usuario.getRol().name(), "acceso", duracion);
    }

    public String generarRefreshToken(Usuario usuario) {
        long duracion = diasRefresh * 24 * 60 * 60 * 1000;
        return construirToken(usuario.getCorreo(), usuario.getRol().name(), "refresh", duracion);
    }
}
