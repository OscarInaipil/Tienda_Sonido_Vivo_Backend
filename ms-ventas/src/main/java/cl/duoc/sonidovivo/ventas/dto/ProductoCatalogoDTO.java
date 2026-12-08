package cl.duoc.sonidovivo.ventas.dto;

public record ProductoCatalogoDTO(
        String codigo,
        String nombre,
        String marca,
        String modelo,
        String descripcion,
        Integer precio,
        Integer stock,
        Integer stockCritico,
        Integer descuento,
        String imagen,
        String categoria,
        Long categoriaId
) {
}
