package cl.duoc.sonidovivo.auth.dto;

import jakarta.validation.constraints.NotBlank;

public record RefreshDTO(
        @NotBlank(message = "El refresh token es obligatorio")
        String refreshToken
) {
}
