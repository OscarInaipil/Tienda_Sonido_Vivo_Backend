package cl.duoc.sonidovivo.common.excepcion;

public record ErrorRespuesta(int status, String error, String mensaje, String ruta) {
}
