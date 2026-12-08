package cl.duoc.sonidovivo.ventas.descuento;

public class SinDescuento implements ReglaDescuento {

    @Override
    public boolean aplica(String cupon) {
        return cupon == null;
    }

    @Override
    public int calcularDescuento(int subtotal) {
        return 0;
    }
}
