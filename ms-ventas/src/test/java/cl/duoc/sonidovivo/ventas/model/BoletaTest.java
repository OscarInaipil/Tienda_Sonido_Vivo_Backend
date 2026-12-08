package cl.duoc.sonidovivo.ventas.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class BoletaTest {

    @Test
    void agregarDetalleAsociaBoletaYIgnoraNulos() {
        Boleta boleta = new Boleta();
        DetalleBoleta detalle = new DetalleBoleta();
        detalle.setProductoCodigo("GA001");
        detalle.setProductoNombre("Guitarra Acústica");
        detalle.setCantidad(2);
        detalle.setPrecioUnitario(100000);
        detalle.setSubtotal(200000);

        boleta.agregarDetalle(detalle);
        boleta.agregarDetalle(null);

        assertThat(boleta.getDetalles()).hasSize(1);
        assertThat(boleta.getDetalles().get(0).getBoleta()).isSameAs(boleta);
    }

    @Test
    void estaEntregadaSoloRetornaTrueCuandoEstadoEsEntregada() {
        Boleta boleta = new Boleta();
        boleta.setFecha(LocalDateTime.now());

        boleta.setEstado(EstadoBoleta.PAGADA);
        assertThat(boleta.estaEntregada()).isFalse();

        boleta.setEstado(EstadoBoleta.ENVIADA);
        assertThat(boleta.estaEntregada()).isFalse();

        boleta.setEstado(EstadoBoleta.ANULADA);
        assertThat(boleta.estaEntregada()).isFalse();

        boleta.setEstado(EstadoBoleta.ENTREGADA);
        assertThat(boleta.estaEntregada()).isTrue();
    }

    @Test
    void aplicarTotalesCalculaTotalCorrectamente() {
        Boleta boleta = new Boleta();

        boleta.aplicarTotales(100000, 10000, 4990);

        assertThat(boleta.getSubtotal()).isEqualTo(100000);
        assertThat(boleta.getDescuento()).isEqualTo(10000);
        assertThat(boleta.getDespacho()).isEqualTo(4990);
        assertThat(boleta.getTotal()).isEqualTo(94990);
    }
}
