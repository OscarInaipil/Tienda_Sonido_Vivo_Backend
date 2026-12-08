package cl.duoc.sonidovivo.ventas.dto;

import cl.duoc.sonidovivo.ventas.model.DetalleBoleta;

public record DetalleBoletaDTO(String codigo, String nombre, Integer cantidad, Integer precioUnitario, Integer subtotal) {

    public static DetalleBoletaDTO desde(DetalleBoleta d) {
        return new DetalleBoletaDTO(
                d.getProductoCodigo(),
                d.getProductoNombre(),
                d.getCantidad(),
                d.getPrecioUnitario(),
                d.getSubtotal()
        );
    }
}
