package cl.duoc.sonidovivo.catalogo.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.duoc.sonidovivo.common.excepcion.ConflictoException;
import org.junit.jupiter.api.Test;

class ProductoTest {

    private Producto crearProducto(int precio, int stock, int stockCritico, Integer descuento) {
        Producto p = new Producto();
        p.setCodigo("GE001");
        p.setNombre("Guitarra Eléctrica");
        p.setPrecio(precio);
        p.setStock(stock);
        p.setStockCritico(stockCritico);
        p.setDescuento(descuento);
        return p;
    }

    @Test
    void precioFinalCalculaDescuentosYRedondeaADecenaCercana() {
        assertThat(crearProducto(249990, 5, 3, 0).precioFinal()).isEqualTo(249990);
        assertThat(crearProducto(249990, 5, 3, null).precioFinal()).isEqualTo(249990);
        assertThat(crearProducto(299990, 5, 3, 10).precioFinal()).isEqualTo(269990);
        assertThat(crearProducto(249990, 5, 3, 15).precioFinal()).isEqualTo(212490);
        assertThat(crearProducto(100000, 5, 3, 25).precioFinal()).isEqualTo(75000);
        assertThat(crearProducto(1000, 5, 3, 30).precioFinal()).isEqualTo(700);
        assertThat(crearProducto(110, 5, 3, 10).precioFinal()).isEqualTo(100);
    }

    @Test
    void descontarStockFuncionaHastaCeroYValidaErrores() {
        Producto p = crearProducto(100000, 5, 3, 0);

        p.descontarStock(2);
        assertThat(p.getStock()).isEqualTo(3);

        p.descontarStock(3);
        assertThat(p.getStock()).isZero();

        assertThatThrownBy(() -> p.descontarStock(1))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("Stock insuficiente para GE001: quedan 0");

        assertThatThrownBy(() -> p.descontarStock(0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("La cantidad debe ser mayor a 0");

        assertThatThrownBy(() -> p.descontarStock(-2))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("La cantidad debe ser mayor a 0");
    }

    @Test
    void restaurarStockSumaYValidaCantidadPositiva() {
        Producto p = crearProducto(100000, 2, 3, 0);

        p.restaurarStock(4);
        assertThat(p.getStock()).isEqualTo(6);

        assertThatThrownBy(() -> p.restaurarStock(0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("La cantidad debe ser mayor a 0");

        assertThatThrownBy(() -> p.restaurarStock(-1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("La cantidad debe ser mayor a 0");
    }

    @Test
    void esStockCriticoEvaluaMenorIgualQueStockCritico() {
        assertThat(crearProducto(100000, 2, 3, 0).esStockCritico()).isTrue();
        assertThat(crearProducto(100000, 3, 3, 0).esStockCritico()).isTrue();
        assertThat(crearProducto(100000, 4, 3, 0).esStockCritico()).isFalse();
    }

    @Test
    void precioFinalManejaCeroCienPorcientoYEmpateDeRedondeo() {
        assertThat(crearProducto(0, 5, 3, 0).precioFinal()).isZero();
        assertThat(crearProducto(0, 5, 3, 15).precioFinal()).isZero();
        assertThat(crearProducto(199990, 5, 3, 100).precioFinal()).isZero();
        assertThat(crearProducto(100, 5, 3, 15).precioFinal()).isEqualTo(90);
        assertThat(crearProducto(100, 5, 3, 25).precioFinal()).isEqualTo(80);
    }
}
