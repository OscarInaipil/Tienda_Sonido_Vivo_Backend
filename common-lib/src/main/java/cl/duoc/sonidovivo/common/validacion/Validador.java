package cl.duoc.sonidovivo.common.validacion;

public interface Validador<T> {

    boolean esValido(T valor);

    String mensajeError();
}
