package cl.duoc.sonidovivo.auth.validacion;

import cl.duoc.sonidovivo.common.validacion.Validador;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class ValidadorCorreo implements Validador<String> {

    private static final List<String> DOMINIOS_PERMITIDOS = List.of("@duoc.cl", "@profesor.duoc.cl", "@gmail.com");

    public String normalizar(String correo) {
        if (correo == null) {
            return "";
        }
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    @Override
    public boolean esValido(String valor) {
        if (valor == null || valor.isBlank()) {
            return false;
        }
        String correo = normalizar(valor);
        for (String dominio : DOMINIOS_PERMITIDOS) {
            if (correo.endsWith(dominio)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String mensajeError() {
        return "Solo se aceptan correos @duoc.cl, @profesor.duoc.cl y @gmail.com";
    }
}
