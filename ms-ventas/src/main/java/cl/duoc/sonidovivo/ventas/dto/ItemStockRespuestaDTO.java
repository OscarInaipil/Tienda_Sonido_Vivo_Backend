package cl.duoc.sonidovivo.ventas.dto;

public record ItemStockRespuestaDTO(
        String codigo,
        String nombre,
        String categoria,
        Integer precioUnitario,
        Integer cantidad,
        Integer stockRestante
) {
}
