package cl.duoc.sonidovivo.common.excepcion;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.lang.reflect.Method;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.core.MethodParameter;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.Errors;
import org.springframework.validation.FieldError;
import org.springframework.validation.Validator;
import org.springframework.validation.annotation.Validated;
import org.springframework.validation.method.MethodValidationResult;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

class BaseExceptionHandlerTest {

    private MockMvc mockMvc;

    @RestControllerAdvice
    static class ConcreteExceptionHandler extends BaseExceptionHandler {
    }

    record DummyBody(String nombre, Integer precio) {
    }

    @RestController
    @RequestMapping("/test")
    static class DummyController {

        @GetMapping("/no-encontrado")
        public void noEncontrado() {
            throw new RecursoNoEncontradoException("Producto no encontrado");
        }

        @GetMapping("/conflicto")
        public void conflicto() {
            throw new ConflictoException("Ya existe el registro");
        }

        @GetMapping("/integridad")
        public void integridad() {
            throw new DataIntegrityViolationException("FK constraint");
        }

        @GetMapping("/credenciales")
        public void credenciales() {
            throw new CredencialesInvalidasException("Credenciales incorrectas");
        }

        @GetMapping("/servicio-no-disponible")
        public void servicioNoDisponible() {
            throw new ServicioNoDisponibleException("Servicio de catálogo no disponible");
        }

        @GetMapping("/prohibido")
        public void prohibido() {
            throw new AccessDeniedException("Acceso denegado");
        }

        @GetMapping("/argumento-invalido")
        public void argumentoInvalido() {
            throw new IllegalArgumentException("La cantidad debe ser mayor a 0");
        }

        @PostMapping("/validacion-cuerpo")
        public void validacionCuerpo(@Validated @RequestBody DummyBody body) {
        }

        @GetMapping("/validacion-metodo")
        public void validacionMetodo() throws NoSuchMethodException {
            Method metodo = DummyController.class.getDeclaredMethod("validacionCuerpo", DummyBody.class);
            MethodParameter param = new MethodParameter(metodo, 0);
            ParameterValidationResult res1 = new ParameterValidationResult(
                    param,
                    null,
                    List.of(new FieldError("items", "cantidad", "La cantidad debe ser mayor a 0")),
                    null,
                    null,
                    null,
                    (err, type) -> null
            );
            ParameterValidationResult res2 = new ParameterValidationResult(
                    param,
                    null,
                    List.of(new DefaultMessageSourceResolvable(new String[]{"NotBlank"}, null, "El código es obligatorio")),
                    null,
                    null,
                    null,
                    (err, type) -> null
            );
            MethodValidationResult validacion = MethodValidationResult.create(this, metodo, List.of(res1, res2));
            throw new HandlerMethodValidationException(validacion);
        }

        @GetMapping("/entero/{id}")
        public void tipoEntero(@PathVariable Integer id) {
        }

        @GetMapping("/error-general")
        public void errorGeneral() throws Exception {
            throw new Exception("Falla interna simulada");
        }
    }

    static class DummyValidator implements Validator {

        @Override
        public boolean supports(Class<?> clazz) {
            return DummyBody.class.isAssignableFrom(clazz);
        }

        @Override
        public void validate(Object target, Errors errors) {
            DummyBody body = (DummyBody) target;
            if (body.nombre() == null || body.nombre().isBlank()) {
                errors.rejectValue("nombre", "NotBlank", "El nombre es obligatorio");
            }
            if (body.precio() == null) {
                errors.rejectValue("precio", "NotNull", "El precio es obligatorio");
            }
        }
    }

    @BeforeEach
    void configurar() {
        mockMvc = MockMvcBuilders.standaloneSetup(new DummyController())
                .setControllerAdvice(new ConcreteExceptionHandler())
                .setValidator(new DummyValidator())
                .build();
    }

    @Test
    void manejaRecursoNoEncontrado404() throws Exception {
        mockMvc.perform(get("/test/no-encontrado"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("No encontrado"))
                .andExpect(jsonPath("$.mensaje").value("Producto no encontrado"))
                .andExpect(jsonPath("$.ruta").value("/test/no-encontrado"));
    }

    @Test
    void manejaConflictoYIntegridad409() throws Exception {
        mockMvc.perform(get("/test/conflicto"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflicto"))
                .andExpect(jsonPath("$.mensaje").value("Ya existe el registro"))
                .andExpect(jsonPath("$.ruta").value("/test/conflicto"));

        mockMvc.perform(get("/test/integridad"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflicto"))
                .andExpect(jsonPath("$.mensaje").value(
                        "No se puede realizar la operación porque el registro está asociado a otros datos o ya existe"))
                .andExpect(jsonPath("$.ruta").value("/test/integridad"));
    }

    @Test
    void manejaCredencialesInvalidas401() throws Exception {
        mockMvc.perform(get("/test/credenciales"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.error").value("No autorizado"))
                .andExpect(jsonPath("$.mensaje").value("Credenciales incorrectas"))
                .andExpect(jsonPath("$.ruta").value("/test/credenciales"));
    }

    @Test
    void manejaServicioNoDisponible503() throws Exception {
        mockMvc.perform(get("/test/servicio-no-disponible"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.error").value("Servicio no disponible"))
                .andExpect(jsonPath("$.mensaje").value("Servicio de catálogo no disponible"))
                .andExpect(jsonPath("$.ruta").value("/test/servicio-no-disponible"));
    }

    @Test
    void manejaAccessDenied403() throws Exception {
        mockMvc.perform(get("/test/prohibido"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.error").value("Prohibido"))
                .andExpect(jsonPath("$.mensaje").value("No tiene permisos para esta acción"))
                .andExpect(jsonPath("$.ruta").value("/test/prohibido"));
    }

    @Test
    void manejaErroresDeValidacionYArgumentos400() throws Exception {
        mockMvc.perform(get("/test/argumento-invalido"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Datos inválidos"))
                .andExpect(jsonPath("$.mensaje").value("La cantidad debe ser mayor a 0"))
                .andExpect(jsonPath("$.ruta").value("/test/argumento-invalido"));

        mockMvc.perform(post("/test/validacion-cuerpo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"\",\"precio\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Datos inválidos"))
                .andExpect(jsonPath("$.mensaje").value("nombre: El nombre es obligatorio; precio: El precio es obligatorio"))
                .andExpect(jsonPath("$.ruta").value("/test/validacion-cuerpo"));

        mockMvc.perform(get("/test/validacion-metodo"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Datos inválidos"))
                .andExpect(jsonPath("$.mensaje").value("cantidad: La cantidad debe ser mayor a 0; El código es obligatorio"))
                .andExpect(jsonPath("$.ruta").value("/test/validacion-metodo"));

        mockMvc.perform(post("/test/validacion-cuerpo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{json-malo"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Datos inválidos"))
                .andExpect(jsonPath("$.mensaje").value("El JSON enviado no es válido"));

        mockMvc.perform(get("/test/entero/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Datos inválidos"))
                .andExpect(jsonPath("$.mensaje").value("El valor 'abc' no es válido para id"));
    }

    @Test
    void manejaMetodoNoPermitido405YErrorGeneral500() throws Exception {
        mockMvc.perform(post("/test/no-encontrado"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.error").value("Método no permitido"));

        mockMvc.perform(get("/test/error-general"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Error del servidor"))
                .andExpect(jsonPath("$.mensaje").value("Ocurrió un error inesperado"))
                .andExpect(jsonPath("$.ruta").value("/test/error-general"));
    }
}
