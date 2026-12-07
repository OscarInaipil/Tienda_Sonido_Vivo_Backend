package cl.duoc.sonidovivo.common.excepcion;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@Slf4j
public abstract class BaseExceptionHandler {

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ErrorRespuesta> noEncontrado(RecursoNoEncontradoException ex, HttpServletRequest request) {
        return responder(HttpStatus.NOT_FOUND, "No encontrado", ex.getMessage(), request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorRespuesta> rutaNoExiste(NoResourceFoundException ex, HttpServletRequest request) {
        return responder(HttpStatus.NOT_FOUND, "No encontrado", "La ruta no existe", request);
    }

    @ExceptionHandler(ConflictoException.class)
    public ResponseEntity<ErrorRespuesta> conflicto(ConflictoException ex, HttpServletRequest request) {
        return responder(HttpStatus.CONFLICT, "Conflicto", ex.getMessage(), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorRespuesta> datosRelacionados(DataIntegrityViolationException ex, HttpServletRequest request) {
        return responder(
                HttpStatus.CONFLICT,
                "Conflicto",
                "No se puede realizar la operación porque el registro está asociado a otros datos o ya existe",
                request
        );
    }

    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<ErrorRespuesta> credenciales(CredencialesInvalidasException ex, HttpServletRequest request) {
        return responder(HttpStatus.UNAUTHORIZED, "No autorizado", ex.getMessage(), request);
    }

    @ExceptionHandler(ServicioNoDisponibleException.class)
    public ResponseEntity<ErrorRespuesta> servicioNoDisponible(ServicioNoDisponibleException ex, HttpServletRequest request) {
        return responder(HttpStatus.SERVICE_UNAVAILABLE, "Servicio no disponible", ex.getMessage(), request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorRespuesta> sinPermiso(AccessDeniedException ex, HttpServletRequest request) {
        return responder(HttpStatus.FORBIDDEN, "Prohibido", "No tiene permisos para esta acción", request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorRespuesta> validacion(MethodArgumentNotValidException ex, HttpServletRequest request) {
        StringBuilder mensaje = new StringBuilder();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            if (!mensaje.isEmpty()) {
                mensaje.append("; ");
            }
            mensaje.append(error.getField()).append(": ").append(error.getDefaultMessage());
        }
        return responder(HttpStatus.BAD_REQUEST, "Datos inválidos", mensaje.toString(), request);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorRespuesta> validacionMetodo(HandlerMethodValidationException ex, HttpServletRequest request) {
        StringBuilder mensaje = new StringBuilder();
        for (ParameterValidationResult resultado : ex.getParameterValidationResults()) {
            for (MessageSourceResolvable error : resultado.getResolvableErrors()) {
                if (!mensaje.isEmpty()) {
                    mensaje.append("; ");
                }
                if (error instanceof FieldError fieldError) {
                    mensaje.append(fieldError.getField()).append(": ").append(fieldError.getDefaultMessage());
                } else {
                    mensaje.append(error.getDefaultMessage());
                }
            }
        }
        return responder(HttpStatus.BAD_REQUEST, "Datos inválidos", mensaje.toString(), request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorRespuesta> datosInvalidos(IllegalArgumentException ex, HttpServletRequest request) {
        return responder(HttpStatus.BAD_REQUEST, "Datos inválidos", ex.getMessage(), request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorRespuesta> jsonInvalido(HttpMessageNotReadableException ex, HttpServletRequest request) {
        return responder(HttpStatus.BAD_REQUEST, "Datos inválidos", "El JSON enviado no es válido", request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorRespuesta> tipoInvalido(MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        String mensaje = "El valor '" + ex.getValue() + "' no es válido para " + ex.getName();
        return responder(HttpStatus.BAD_REQUEST, "Datos inválidos", mensaje, request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorRespuesta> metodoNoPermitido(HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
        return responder(HttpStatus.METHOD_NOT_ALLOWED, "Método no permitido", ex.getMessage(), request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorRespuesta> general(Exception ex, HttpServletRequest request) {
        log.error("Error no controlado en {}", request.getRequestURI(), ex);
        return responder(HttpStatus.INTERNAL_SERVER_ERROR, "Error del servidor", "Ocurrió un error inesperado", request);
    }

    protected ResponseEntity<ErrorRespuesta> responder(
            HttpStatus status, String error, String mensaje, HttpServletRequest request) {
        ErrorRespuesta respuesta = new ErrorRespuesta(status.value(), error, mensaje, request.getRequestURI());
        return ResponseEntity.status(status).body(respuesta);
    }
}
