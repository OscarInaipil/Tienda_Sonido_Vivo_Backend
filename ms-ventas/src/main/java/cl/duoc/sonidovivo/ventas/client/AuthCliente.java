package cl.duoc.sonidovivo.ventas.client;

import cl.duoc.sonidovivo.ventas.dto.UsuarioResumenDTO;

public interface AuthCliente {

    UsuarioResumenDTO obtenerPorCorreo(String correo);
}
