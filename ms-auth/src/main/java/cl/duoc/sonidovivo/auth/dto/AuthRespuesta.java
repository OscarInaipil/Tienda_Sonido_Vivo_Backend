package cl.duoc.sonidovivo.auth.dto;

public record AuthRespuesta(String token, String refreshToken, UsuarioDTO usuario) {
}
