package cl.duoc.sonidovivo.ventas.dto;

import cl.duoc.sonidovivo.ventas.model.Boleta;
import java.time.LocalDateTime;
import java.util.List;

public record BoletaDTO(
        Long numero,
        LocalDateTime fecha,
        String estado,
        String clienteRun,
        String clienteNombre,
        String clienteCorreo,
        String cupon,
        Integer subtotal,
        Integer descuento,
        Integer despacho,
        Integer total,
        String calle,
        String depto,
        String region,
        String comuna,
        String indicaciones,
        List<DetalleBoletaDTO> detalles
) {

    public static BoletaDTO desde(Boleta b) {
        return new BoletaDTO(
                b.getNumero(),
                b.getFecha(),
                b.getEstado().name(),
                b.getUsuarioRun(),
                b.getUsuarioNombre(),
                b.getUsuarioCorreo(),
                b.getCupon(),
                b.getSubtotal(),
                b.getDescuento(),
                b.getDespacho(),
                b.getTotal(),
                b.getCalle(),
                b.getDepto(),
                b.getRegion(),
                b.getComuna(),
                b.getIndicaciones(),
                b.getDetalles().stream().map(DetalleBoletaDTO::desde).toList()
        );
    }
}
