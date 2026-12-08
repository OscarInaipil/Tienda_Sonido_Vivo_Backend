package cl.duoc.sonidovivo.ventas.dto;

import java.time.LocalDate;

public record UsuarioResumenDTO(
        String run,
        String nombre,
        String apellidos,
        String correo,
        String rol,
        String region,
        String comuna,
        String direccion,
        LocalDate nacimiento
) {

    public String nombreCompleto() {
        String n = nombre != null ? nombre.trim() : "";
        String a = apellidos != null ? apellidos.trim() : "";
        if (n.isEmpty()) {
            return a;
        }
        if (a.isEmpty()) {
            return n;
        }
        return n + " " + a;
    }
}
