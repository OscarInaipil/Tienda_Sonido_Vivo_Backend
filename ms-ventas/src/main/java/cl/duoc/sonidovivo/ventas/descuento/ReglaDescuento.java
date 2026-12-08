package cl.duoc.sonidovivo.ventas.descuento;

public interface ReglaDescuento {

    boolean aplica(String cupon);

    int calcularDescuento(int subtotal);
}
