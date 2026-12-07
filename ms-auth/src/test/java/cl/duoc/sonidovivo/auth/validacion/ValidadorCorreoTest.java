package cl.duoc.sonidovivo.auth.validacion;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ValidadorCorreoTest {

    private final ValidadorCorreo validador = new ValidadorCorreo();

    @Test
    void normalizarRecortaEspaciosYPasaAMinusculas() {
        assertThat(validador.normalizar("  Ana.Perez@DUOC.CL  ")).isEqualTo("ana.perez@duoc.cl");
        assertThat(validador.normalizar(null)).isEmpty();
    }

    @Test
    void aceptaDominiosPermitidosInclusoConMayusculasYEspacios() {
        assertThat(validador.esValido("c.pizarro@duoc.cl")).isTrue();
        assertThat(validador.esValido("  M.CONTRERAS@PROFESOR.DUOC.CL ")).isTrue();
        assertThat(validador.esValido("FSoto2000@Gmail.com")).isTrue();
    }

    @Test
    void rechazaOtrosDominiosONulosOVacios() {
        assertThat(validador.esValido("usuario@hotmail.com")).isFalse();
        assertThat(validador.esValido("usuario@yahoo.cl")).isFalse();
        assertThat(validador.esValido(null)).isFalse();
        assertThat(validador.esValido("")).isFalse();
        assertThat(validador.esValido("   ")).isFalse();
    }

    @Test
    void mensajeErrorDevuelveDominiosPermitidos() {
        assertThat(validador.mensajeError())
                .isEqualTo("Solo se aceptan correos @duoc.cl, @profesor.duoc.cl y @gmail.com");
    }
}
