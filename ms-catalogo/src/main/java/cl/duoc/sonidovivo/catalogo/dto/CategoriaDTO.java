package cl.duoc.sonidovivo.catalogo.dto;

import cl.duoc.sonidovivo.catalogo.model.Categoria;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoriaDTO(
        Long id,

        @NotBlank(message = "El nombre de la categoría es obligatorio")
        @Size(max = 60, message = "El nombre tiene máximo 60 caracteres")
        String nombre,

        Integer cantidadProductos
) {

    public CategoriaDTO(Long id, String nombre) {
        this(id, nombre, 0);
    }

    public static CategoriaDTO desde(Categoria c) {
        return new CategoriaDTO(c.getId(), c.getNombre(), 0);
    }

    public static CategoriaDTO desde(Categoria c, int cantidadProductos) {
        return new CategoriaDTO(c.getId(), c.getNombre(), cantidadProductos);
    }
}
