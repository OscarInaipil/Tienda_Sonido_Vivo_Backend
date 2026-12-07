package cl.duoc.sonidovivo.catalogo.dto;

public record ItemStockRespuestaDTO(
        String codigo,
        String nombre,
        String categoria,
        Integer precioUnitario,
        Integer cantidad,
        Integer stockRestante
) {
}
