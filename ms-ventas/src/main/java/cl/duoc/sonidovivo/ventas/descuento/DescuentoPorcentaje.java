package cl.duoc.sonidovivo.ventas.descuento;

public class DescuentoPorcentaje implements ReglaDescuento {

    private final String codigoCupon;
    private final int porcentaje;

    public DescuentoPorcentaje(String codigoCupon, int porcentaje) {
        this.codigoCupon = codigoCupon;
        this.porcentaje = porcentaje;
    }

    @Override
    public boolean aplica(String cupon) {
        return codigoCupon.equals(cupon);
    }

    @Override
    public int calcularDescuento(int subtotal) {
        return (int) Math.round(subtotal * porcentaje / 100.0);
    }
}
