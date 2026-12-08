package cl.duoc.sonidovivo.ventas.descuento;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class CalculadoraDescuentoTest {

    private final CalculadoraDescuento calculadora = new CalculadoraDescuento();

    @Test
    void aplicaDescuentoPolimorficoParaCuponesValidos() {
        assertThat(calculadora.calcularDescuento("sonidovivo10", 100000)).isEqualTo(10000);
        assertThat(calculadora.calcularDescuento("  SONIDOVIVO10 ", 129995)).isEqualTo(13000);
        assertThat(calculadora.calcularDescuento("musico5", 100000)).isEqualTo(5000);
        assertThat(calculadora.validarCupon(" musico5 ")).isEqualTo("MUSICO5");
    }

    @Test
    void cuponNuloOVacioNoAplicaDescuento() {
        assertThat(calculadora.limpiarCupon(null)).isNull();
        assertThat(calculadora.limpiarCupon("   ")).isNull();
        assertThat(calculadora.validarCupon(null)).isNull();
        assertThat(calculadora.validarCupon("")).isNull();
        assertThat(calculadora.calcularDescuento(null, 100000)).isZero();
        assertThat(calculadora.calcularDescuento("   ", 100000)).isZero();
    }

    @Test
    void cuponInvalidoLanzaIllegalArgumentException() {
        assertThatThrownBy(() -> calculadora.validarCupon("gratis100"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("El cupón GRATIS100 no es válido");

        assertThatThrownBy(() -> calculadora.calcularDescuento("invalido", 50000))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("El cupón INVALIDO no es válido");
    }

    @Test
    void calcularDespachoEsGratisSobre150000YCobra4990Hasta150000() {
        assertThat(calculadora.calcularDespacho(150001)).isZero();
        assertThat(calculadora.calcularDespacho(200000)).isZero();
        assertThat(calculadora.calcularDespacho(150000)).isEqualTo(4990);
        assertThat(calculadora.calcularDespacho(100000)).isEqualTo(4990);
    }

    @Test
    void reglasDeDescuentoImplementanComportamientoPolimorfico() {
        ReglaDescuento reglaDiez = new DescuentoPorcentaje("SONIDOVIVO10", 10);
        ReglaDescuento sinRegla = new SinDescuento();

        assertThat(reglaDiez.aplica("SONIDOVIVO10")).isTrue();
        assertThat(reglaDiez.aplica("MUSICO5")).isFalse();
        assertThat(reglaDiez.calcularDescuento(100000)).isEqualTo(10000);

        assertThat(sinRegla.aplica(null)).isTrue();
        assertThat(sinRegla.aplica("SONIDOVIVO10")).isFalse();
        assertThat(sinRegla.calcularDescuento(100000)).isZero();
    }
}
