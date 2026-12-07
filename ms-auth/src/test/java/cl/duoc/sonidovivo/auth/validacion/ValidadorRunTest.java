package cl.duoc.sonidovivo.auth.validacion;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ValidadorRunTest {

    private final ValidadorRun validador = new ValidadorRun();

    @Test
    void limpiarEliminaPuntosGuionesEspaciosYPasaAMayusculas() {
        assertThat(validador.limpiar("19.011.022-2")).isEqualTo("190110222");
        assertThat(validador.limpiar(" 12.345.678-k ")).isEqualTo("12345678K");
        assertThat(validador.limpiar(null)).isEmpty();
    }

    @Test
    void aceptaRunsValidosDeSieteOchoYNueveCaracteresConCeroYConK() {
        assertThat(validador.esValido("19.011.022-2")).isTrue();
        assertThat(validador.esValido("12345678-5")).isTrue();
        assertThat(validador.esValido("30.000.010-k")).isTrue();
        assertThat(validador.esValido("10000004-0")).isTrue();
        assertThat(validador.esValido("7.654.321-6")).isTrue();
        assertThat(validador.esValido("765432-4")).isTrue();
        assertThat(validador.esValido("19011022-2")).isTrue();
    }

    @Test
    void rechazaDigitoVerificadorIncorrectoFormatoInvalidoOLongitudIncorrecta() {
        assertThat(validador.esValido("12345678-9")).isFalse();
        assertThat(validador.esValido("1234567A-5")).isFalse();
        assertThat(validador.esValido("12345-1")).isFalse();
        assertThat(validador.esValido("1234567890-1")).isFalse();
        assertThat(validador.esValido(null)).isFalse();
        assertThat(validador.esValido("")).isFalse();
        assertThat(validador.esValido("   ")).isFalse();
    }

    @Test
    void mensajeErrorDevuelveTextoEsperado() {
        assertThat(validador.mensajeError()).isEqualTo("El RUN no es válido");
    }
}
