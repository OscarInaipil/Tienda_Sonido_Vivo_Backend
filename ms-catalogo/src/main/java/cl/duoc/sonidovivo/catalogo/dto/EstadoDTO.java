package cl.duoc.sonidovivo.catalogo.dto;

import jakarta.validation.constraints.NotBlank;

public record EstadoDTO(
        @NotBlank(message = "El estado es obligatorio")
        String estado
) {
}
