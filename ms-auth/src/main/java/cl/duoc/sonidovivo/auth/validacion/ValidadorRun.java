package cl.duoc.sonidovivo.auth.validacion;

import cl.duoc.sonidovivo.common.validacion.Validador;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class ValidadorRun implements Validador<String> {

    public String limpiar(String run) {
        if (run == null) {
            return "";
        }
        return run.replace(".", "").replace("-", "").replace(" ", "").toUpperCase(Locale.ROOT);
    }

    @Override
    public boolean esValido(String valor) {
        if (valor == null) {
            return false;
        }
        String run = limpiar(valor);
        if (run.length() < 7 || run.length() > 9) {
            return false;
        }
        String cuerpo = run.substring(0, run.length() - 1);
        char dvIngresado = run.charAt(run.length() - 1);
        if (!cuerpo.matches("\\d+")) {
            return false;
        }
        int suma = 0;
        int multiplicador = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += (cuerpo.charAt(i) - '0') * multiplicador;
            multiplicador = multiplicador == 7 ? 2 : multiplicador + 1;
        }
        int resto = 11 - (suma % 11);
        char dvEsperado;
        if (resto == 11) {
            dvEsperado = '0';
        } else if (resto == 10) {
            dvEsperado = 'K';
        } else {
            dvEsperado = (char) ('0' + resto);
        }
        return dvIngresado == dvEsperado;
    }

    @Override
    public String mensajeError() {
        return "El RUN no es válido";
    }
}
