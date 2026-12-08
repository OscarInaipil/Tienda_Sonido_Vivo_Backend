package cl.duoc.sonidovivo.ventas.repository;

import cl.duoc.sonidovivo.ventas.model.Boleta;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BoletaRepository extends JpaRepository<Boleta, Long> {

    List<Boleta> findAllByOrderByFechaDesc();

    List<Boleta> findByUsuarioCorreoIgnoreCaseOrderByFechaDesc(String correo);
}
