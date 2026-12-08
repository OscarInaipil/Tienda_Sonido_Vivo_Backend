package cl.duoc.sonidovivo.ventas.descuento;

import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class CalculadoraDescuento {

    public static final int COSTO_DESPACHO = 4990;
    public static final int DESPACHO_GRATIS_SOBRE = 150000;

    private final List<ReglaDescuento> reglas = List.of(
            new DescuentoPorcentaje("SONIDOVIVO10", 10),
            new DescuentoPorcentaje("MUSICO5", 5)
    );

    private final ReglaDescuento sinDescuento = new SinDescuento();

    public String limpiarCupon(String cupon) {
        if (cupon == null || cupon.isBlank()) {
            return null;
        }
        return cupon.trim().toUpperCase(Locale.ROOT);
    }

    public String validarCupon(String cupon) {
        String limpio = limpiarCupon(cupon);
        if (limpio == null) {
            return null;
        }
        boolean existe = reglas.stream().anyMatch(regla -> regla.aplica(limpio));
        if (!existe) {
            throw new IllegalArgumentException("El cupón " + limpio + " no es válido");
        }
        return limpio;
    }

    public int calcularDescuento(String cupon, int subtotal) {
        String limpio = validarCupon(cupon);
        if (limpio == null) {
            return sinDescuento.calcularDescuento(subtotal);
        }
        return reglas.stream()
                .filter(regla -> regla.aplica(limpio))
                .findFirst()
                .orElse(sinDescuento)
                .calcularDescuento(subtotal);
    }

    public int calcularDespacho(int subtotal) {
        return subtotal > DESPACHO_GRATIS_SOBRE ? 0 : COSTO_DESPACHO;
    }
}
