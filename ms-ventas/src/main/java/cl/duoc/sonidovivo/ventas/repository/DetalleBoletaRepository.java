package cl.duoc.sonidovivo.ventas.repository;

import cl.duoc.sonidovivo.ventas.model.DetalleBoleta;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DetalleBoletaRepository extends JpaRepository<DetalleBoleta, Long> {
}
