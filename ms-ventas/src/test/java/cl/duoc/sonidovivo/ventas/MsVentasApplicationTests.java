package cl.duoc.sonidovivo.ventas;

import static org.assertj.core.api.Assertions.assertThat;

import cl.duoc.sonidovivo.ventas.model.Boleta;
import cl.duoc.sonidovivo.ventas.model.DetalleBoleta;
import cl.duoc.sonidovivo.ventas.model.EstadoBoleta;
import cl.duoc.sonidovivo.ventas.repository.BoletaRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:ventas_test;MODE=MySQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "eureka.client.enabled=false"
})
class MsVentasApplicationTests {

    @Autowired
    private BoletaRepository boletaRepository;

    @Test
    @Transactional
    void contextoCargaYPersisteBoletaConDetalles() {
        Boleta boleta = new Boleta();
        boleta.setFecha(LocalDateTime.now());
        boleta.setEstado(EstadoBoleta.PAGADA);
        boleta.setUsuarioRun("213334441");
        boleta.setUsuarioNombre("Fernanda Soto Lagos");
        boleta.setUsuarioCorreo("fsoto2000@gmail.com");
        boleta.setCupon("SONIDOVIVO10");
        boleta.setCalle("Av. Pajaritos 3020");
        boleta.setRegion("Región Metropolitana de Santiago");
        boleta.setComuna("Maipú");

        DetalleBoleta detalle = new DetalleBoleta();
        detalle.setProductoCodigo("GA001");
        detalle.setProductoNombre("Guitarra Acústica Folk");
        detalle.setCategoriaNombre("Guitarras Acústicas");
        detalle.setCantidad(1);
        detalle.setPrecioUnitario(100000);
        detalle.setSubtotal(100000);

        boleta.agregarDetalle(detalle);
        boleta.aplicarTotales(100000, 10000, 4990);

        Boleta guardada = boletaRepository.save(boleta);

        assertThat(guardada.getNumero()).isNotNull();
        assertThat(guardada.getTotal()).isEqualTo(94990);

        List<Boleta> porCorreo = boletaRepository.findByUsuarioCorreoIgnoreCaseOrderByFechaDesc("FSOTO2000@GMAIL.COM");
        assertThat(porCorreo).hasSize(1);
        assertThat(porCorreo.get(0).getDetalles()).hasSize(1);
        assertThat(porCorreo.get(0).getDetalles().get(0).getProductoCodigo()).isEqualTo("GA001");
    }
}
