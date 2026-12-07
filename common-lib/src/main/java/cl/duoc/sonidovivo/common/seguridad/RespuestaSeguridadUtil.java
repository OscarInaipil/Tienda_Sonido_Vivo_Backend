package cl.duoc.sonidovivo.common.seguridad;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public final class RespuestaSeguridadUtil {

    private RespuestaSeguridadUtil() {
    }

    public static void escribirError(HttpServletResponse response, int status, String error, String mensaje, String ruta)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        String json = "{\"status\":" + status
                + ",\"error\":\"" + escapar(error)
                + "\",\"mensaje\":\"" + escapar(mensaje)
                + "\",\"ruta\":\"" + escapar(ruta)
                + "\"}";
        response.getWriter().write(json);
    }

    private static String escapar(String valor) {
        if (valor == null) {
            return "";
        }
        return valor.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}
