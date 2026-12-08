package cl.duoc.sonidovivo.ventas.client;

import cl.duoc.sonidovivo.common.excepcion.ConflictoException;
import cl.duoc.sonidovivo.common.excepcion.ErrorRespuesta;
import cl.duoc.sonidovivo.common.excepcion.RecursoNoEncontradoException;
import cl.duoc.sonidovivo.common.excepcion.ServicioNoDisponibleException;
import cl.duoc.sonidovivo.ventas.dto.UsuarioResumenDTO;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class AuthRestClient implements AuthCliente {

    private final RestClient restClient;

    public AuthRestClient(@Qualifier("loadBalancedRestClientBuilder") RestClient.Builder restClientBuilder) {
        this.restClient = restClientBuilder.clone().baseUrl("http://ms-auth").build();
    }

    @Override
    public UsuarioResumenDTO obtenerPorCorreo(String correo) {
        try {
            UsuarioResumenDTO usuario = restClient.get()
                    .uri("/api/v1/usuarios/interno/{correo}", correo)
                    .retrieve()
                    .body(UsuarioResumenDTO.class);
            if (usuario == null) {
                throw new RecursoNoEncontradoException("No existe el usuario " + correo);
            }
            return usuario;
        } catch (HttpClientErrorException ex) {
            throw traducirErrorCliente(ex, correo);
        } catch (RestClientException | IllegalStateException ex) {
            throw new ServicioNoDisponibleException("El servicio de autenticación no está disponible en este momento");
        }
    }

    private RuntimeException traducirErrorCliente(HttpClientErrorException ex, String correo) {
        int status = ex.getStatusCode().value();
        if (status == 404) {
            return new RecursoNoEncontradoException(extraerMensaje(ex, "No existe el usuario " + correo));
        }
        if (status == 409) {
            return new ConflictoException(extraerMensaje(ex, "Conflicto al consultar el usuario " + correo));
        }
        return new IllegalArgumentException(extraerMensaje(ex, "Solicitud inválida al servicio de autenticación"));
    }

    private String extraerMensaje(HttpClientErrorException ex, String porDefecto) {
        try {
            ErrorRespuesta error = ex.getResponseBodyAs(ErrorRespuesta.class);
            if (error != null && error.mensaje() != null && !error.mensaje().isBlank()) {
                return error.mensaje();
            }
        } catch (RuntimeException ignored) {
        }
        String cuerpo = ex.getResponseBodyAsString();
        if (cuerpo != null && !cuerpo.isBlank()) {
            return cuerpo;
        }
        return porDefecto;
    }
}
