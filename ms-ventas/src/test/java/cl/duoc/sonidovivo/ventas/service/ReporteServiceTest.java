package cl.duoc.sonidovivo.ventas.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import cl.duoc.sonidovivo.common.excepcion.ServicioNoDisponibleException;
import cl.duoc.sonidovivo.ventas.client.CatalogoCliente;
import cl.duoc.sonidovivo.ventas.dto.CategoriaCatalogoDTO;
import cl.duoc.sonidovivo.ventas.dto.ProductoCatalogoDTO;
import cl.duoc.sonidovivo.ventas.dto.ResumenDTO;
import cl.duoc.sonidovivo.ventas.model.Boleta;
import cl.duoc.sonidovivo.ventas.model.DetalleBoleta;
import cl.duoc.sonidovivo.ventas.model.EstadoBoleta;
import cl.duoc.sonidovivo.ventas.repository.BoletaRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ReporteServiceTest {

    @Mock
    private BoletaRepository boletaRepository;

    @Mock
    private CatalogoCliente catalogoCliente;

    @InjectMocks
    private ReporteService reporteService;

    @Test
    void generarResumenCalculaTotalesCorrectamenteYExcluyeAnuladas() {
        DetalleBoleta det = new DetalleBoleta();
        det.setProductoCodigo("STRAT01");
        det.setProductoNombre("Fender Stratocaster");
        det.setCategoriaNombre("Guitarras");
        det.setCantidad(2);
        det.setPrecioUnitario(500000);
        det.setSubtotal(1000000);

        Boleta boleta = new Boleta();
        boleta.setNumero(1L);
        boleta.setEstado(EstadoBoleta.PAGADA);
        boleta.setTotal(1000000);
        boleta.agregarDetalle(det);

        DetalleBoleta detAnulado = new DetalleBoleta();
        detAnulado.setProductoCodigo("BA001");
        detAnulado.setProductoNombre("Bajo Anulado");
        detAnulado.setCategoriaNombre("Bajos");
        detAnulado.setCantidad(4);
        detAnulado.setPrecioUnitario(200000);
        detAnulado.setSubtotal(800000);

        Boleta anulada = new Boleta();
        anulada.setNumero(2L);
        anulada.setEstado(EstadoBoleta.ANULADA);
        anulada.setTotal(800000);
        anulada.agregarDetalle(detAnulado);

        CategoriaCatalogoDTO catGuitarras = new CategoriaCatalogoDTO(1L, "Guitarras", 2);
        ProductoCatalogoDTO strat = new ProductoCatalogoDTO(
                "STRAT01", "Fender Stratocaster", "Fender", "Player", "Guitarra",
                500000, 5, 2, 0, "/img/strat.jpg", "Guitarras", 1L);
        ProductoCatalogoDTO acusticaSinId = new ProductoCatalogoDTO(
                "GA001", "Guitarra Acústica", "Yamaha", "F310", "Acústica",
                100000, 3, 1, 0, "/img/ga.jpg", "guitarras", null);

        when(boletaRepository.findAll()).thenReturn(List.of(boleta, anulada));
        when(catalogoCliente.listarCategorias()).thenReturn(List.of(catGuitarras));
        when(catalogoCliente.listarProductos()).thenReturn(List.of(strat, acusticaSinId));

        ResumenDTO resumen = reporteService.generarResumen();

        assertThat(resumen.totalVentas()).isEqualTo(1000000L);
        assertThat(resumen.comprasPagadas()).isEqualTo(1L);
        assertThat(resumen.ticketPromedio()).isEqualTo(1000000L);
        assertThat(resumen.ventasPorCategoria()).containsEntry("Guitarras", 1000000L);
        assertThat(resumen.ventasPorCategoria()).doesNotContainKey("Bajos");
        assertThat(resumen.masVendidos()).hasSize(1);
        assertThat(resumen.masVendidos().get(0).nombre()).isEqualTo("Fender Stratocaster");
        assertThat(resumen.masVendidos().get(0).cantidad()).isEqualTo(2L);
        assertThat(resumen.inventario()).hasSize(1);
        assertThat(resumen.inventario().get(0).categoria()).isEqualTo("Guitarras");
        assertThat(resumen.inventario().get(0).cat()).isEqualTo("Guitarras");
        assertThat(resumen.inventario().get(0).productos()).isEqualTo(2);
        assertThat(resumen.inventario().get(0).unidades()).isEqualTo(8);
        assertThat(resumen.inventario().get(0).valor()).isEqualTo(2800000L);
    }

    @Test
    void generarResumenSinVentasRetornaTotalesEnCero() {
        when(boletaRepository.findAll()).thenReturn(List.of());
        when(catalogoCliente.listarCategorias()).thenReturn(List.of());
        when(catalogoCliente.listarProductos()).thenReturn(List.of());

        ResumenDTO resumen = reporteService.generarResumen();

        assertThat(resumen.totalVentas()).isZero();
        assertThat(resumen.comprasPagadas()).isZero();
        assertThat(resumen.ticketPromedio()).isZero();
        assertThat(resumen.masVendidos()).isEmpty();
        assertThat(resumen.inventario()).isEmpty();
    }

    @Test
    void generarResumenPropaga503CuandoMsCatalogoCae() {
        when(boletaRepository.findAll()).thenReturn(List.of());
        when(catalogoCliente.listarCategorias())
                .thenThrow(new ServicioNoDisponibleException("El servicio de catálogo no está disponible en este momento"));

        assertThatThrownBy(() -> reporteService.generarResumen())
                .isInstanceOf(ServicioNoDisponibleException.class);
    }
}
