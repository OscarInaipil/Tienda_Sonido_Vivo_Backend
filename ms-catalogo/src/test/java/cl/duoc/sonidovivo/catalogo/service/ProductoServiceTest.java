package cl.duoc.sonidovivo.catalogo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.sonidovivo.catalogo.dto.ItemStockRespuestaDTO;
import cl.duoc.sonidovivo.catalogo.dto.MovimientoStockDTO;
import cl.duoc.sonidovivo.catalogo.dto.PaginaDTO;
import cl.duoc.sonidovivo.catalogo.dto.ProductoDTO;
import cl.duoc.sonidovivo.catalogo.model.Categoria;
import cl.duoc.sonidovivo.catalogo.model.Producto;
import cl.duoc.sonidovivo.catalogo.repository.CategoriaRepository;
import cl.duoc.sonidovivo.catalogo.repository.ProductoRepository;
import cl.duoc.sonidovivo.common.excepcion.ConflictoException;
import cl.duoc.sonidovivo.common.excepcion.RecursoNoEncontradoException;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private CategoriaRepository categoriaRepository;

    @InjectMocks
    private ProductoService productoService;

    private static Categoria guitarras() {
        Categoria c = new Categoria("Guitarras Eléctricas");
        c.setId(2L);
        return c;
    }

    private static Producto producto(String codigo, String nombre, String marca) {
        Producto p = new Producto();
        p.setCodigo(codigo);
        p.setNombre(nombre);
        p.setMarca(marca);
        p.setModelo("X");
        p.setPrecio(100000);
        p.setStock(5);
        p.setStockCritico(3);
        p.setDescuento(0);
        p.setCategoria(guitarras());
        return p;
    }

    private static ProductoDTO nuevo(String codigo, String categoria, Long categoriaId) {
        return new ProductoDTO(codigo, "Guitarra de prueba", "Squier", "Affinity", "desc",
                249990, 5, null, null, "/img/guitarras-electricas.jpg", categoria, categoriaId);
    }

    @Test
    void crearConCodigoRepetidoLanzaConflicto() {
        when(productoRepository.existsById("GE001")).thenReturn(true);

        assertThatThrownBy(() -> productoService.crear(nuevo("ge001", "Guitarras Eléctricas", null)))
                .isInstanceOf(ConflictoException.class);
        verify(productoRepository, never()).save(any());
    }

    @Test
    void crearConNombreDeCategoriaGuardaEnMayusculasYConValoresPorDefecto() {
        when(productoRepository.existsById("GE099")).thenReturn(false);
        when(categoriaRepository.findByNombreIgnoreCase("Guitarras Eléctricas")).thenReturn(Optional.of(guitarras()));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductoDTO creado = productoService.crear(nuevo(" ge099 ", "Guitarras Eléctricas", null));

        assertThat(creado.codigo()).isEqualTo("GE099");
        assertThat(creado.categoria()).isEqualTo("Guitarras Eléctricas");
        assertThat(creado.stockCritico()).isEqualTo(3);
        assertThat(creado.descuento()).isZero();
    }

    @Test
    void crearSinCodigoLanzaErrorDeDatos() {
        assertThatThrownBy(() -> productoService.crear(nuevo(null, "Guitarras Eléctricas", null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("El código es obligatorio");
    }

    @Test
    void crearConCodigoEnBlancoLanzaErrorDeDatos() {
        assertThatThrownBy(() -> productoService.crear(nuevo("   ", "Guitarras Eléctricas", null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("El código es obligatorio");
    }

    @Test
    void crearSinCategoriaLanzaErrorDeDatos() {
        when(productoRepository.existsById("GE099")).thenReturn(false);

        assertThatThrownBy(() -> productoService.crear(nuevo("GE099", null, null)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void obtenerProductoQueNoExisteLanza404() {
        when(productoRepository.findById("XX999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productoService.obtener("xx999"))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void listarFiltraPorTextoEnNombreOMarca() {
        when(productoRepository.findAll()).thenReturn(List.of(
                producto("GE001", "Guitarra Eléctrica Stratocaster", "Squier"),
                producto("GE002", "Guitarra Eléctrica Les Paul", "Epiphone")));

        List<ProductoDTO> resultado = productoService.listar(null, "epiph");

        assertThat(resultado).extracting(ProductoDTO::codigo).containsExactly("GE002");
    }

    @Test
    void listarPaginadoNormalizaParametrosYCalculaPaginas() {
        when(productoRepository.findAll()).thenReturn(List.of(
                producto("GE001", "Uno", "M"),
                producto("GE002", "Dos", "M"),
                producto("GE003", "Tres", "M")));

        PaginaDTO<ProductoDTO> pagina = productoService.listarPaginado(-1, 0, null, null);
        assertThat(pagina.pagina()).isZero();
        assertThat(pagina.totalPaginas()).isEqualTo(1);
        assertThat(pagina.totalElementos()).isEqualTo(3);
        assertThat(pagina.contenido()).hasSize(3);

        PaginaDTO<ProductoDTO> segunda = productoService.listarPaginado(1, 2, null, null);
        assertThat(segunda.pagina()).isEqualTo(1);
        assertThat(segunda.totalPaginas()).isEqualTo(2);
        assertThat(segunda.contenido()).extracting(ProductoDTO::codigo).containsExactly("GE003");
    }

    @Test
    void actualizarYModificarDatosYEliminarFuncionan() {
        Producto existente = producto("GE001", "Antigua", "Squier");
        when(productoRepository.findById("GE001")).thenReturn(Optional.of(existente));
        when(categoriaRepository.findById(2L)).thenReturn(Optional.of(guitarras()));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        ProductoDTO actualizado = productoService.actualizar("ge001", nuevo("OTRO", null, 2L));
        assertThat(actualizado.codigo()).isEqualTo("GE001");
        assertThat(actualizado.nombre()).isEqualTo("Guitarra de prueba");

        productoService.eliminar("ge001");
        verify(productoRepository).delete(existente);
    }

    @Test
    void ofertasYCriticosDevuelvenResultadosDelRepositorio() {
        Producto oferta = producto("GE001", "Oferta", "Squier");
        oferta.setDescuento(15);
        Producto critico = producto("GE005", "Critico", "Epiphone");
        critico.setStock(2);

        when(productoRepository.findByDescuentoGreaterThan(0)).thenReturn(List.of(oferta));
        when(productoRepository.buscarStockCritico()).thenReturn(List.of(critico));

        assertThat(productoService.ofertas()).extracting(ProductoDTO::codigo).containsExactly("GE001");
        assertThat(productoService.criticos()).extracting(ProductoDTO::codigo).containsExactly("GE005");
    }

    @Test
    void descontarStockAgrupaDuplicadosYCalculaPrecioFinal() {
        Producto p1 = producto("GE001", "Stratocaster", "Squier");
        p1.setPrecio(249990);
        p1.setDescuento(15);
        p1.setStock(5);
        Producto p2 = producto("GE002", "Les Paul", "Epiphone");
        p2.setPrecio(100000);
        p2.setDescuento(0);
        p2.setStock(4);

        when(productoRepository.findById("GE001")).thenReturn(Optional.of(p1));
        when(productoRepository.findById("GE002")).thenReturn(Optional.of(p2));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        List<ItemStockRespuestaDTO> res = productoService.descontarStock(List.of(
                new MovimientoStockDTO("ge001", 1),
                new MovimientoStockDTO("GE002", 2),
                new MovimientoStockDTO(" GE001 ", 2)
        ));

        assertThat(res).hasSize(2);
        assertThat(res.get(0).codigo()).isEqualTo("GE001");
        assertThat(res.get(0).cantidad()).isEqualTo(3);
        assertThat(res.get(0).stockRestante()).isEqualTo(2);
        assertThat(res.get(0).precioUnitario()).isEqualTo(212490);
        assertThat(res.get(1).codigo()).isEqualTo("GE002");
        assertThat(res.get(1).stockRestante()).isEqualTo(2);
    }

    @Test
    void descontarStockValidaListaItemsNulosCodigosCantidadesYErroresDeNegocio() {
        assertThatThrownBy(() -> productoService.descontarStock(null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> productoService.descontarStock(List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> productoService.descontarStock(Collections.singletonList(null)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> productoService.descontarStock(List.of(new MovimientoStockDTO(" ", 1))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> productoService.descontarStock(List.of(new MovimientoStockDTO("GE001", 0))))
                .isInstanceOf(IllegalArgumentException.class);

        when(productoRepository.findById("NO999")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> productoService.descontarStock(List.of(new MovimientoStockDTO("NO999", 1))))
                .isInstanceOf(RecursoNoEncontradoException.class);

        Producto p = producto("GE001", "Strat", "Squier");
        p.setStock(1);
        when(productoRepository.findById("GE001")).thenReturn(Optional.of(p));
        assertThatThrownBy(() -> productoService.descontarStock(List.of(new MovimientoStockDTO("GE001", 3))))
                .isInstanceOf(ConflictoException.class);
    }

    @Test
    void restaurarStockAgrupaYSumaUnidades() {
        Producto p = producto("GE001", "Strat", "Squier");
        p.setStock(2);
        when(productoRepository.findById("GE001")).thenReturn(Optional.of(p));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> inv.getArgument(0));

        List<ItemStockRespuestaDTO> res = productoService.restaurarStock(List.of(
                new MovimientoStockDTO("ge001", 1),
                new MovimientoStockDTO("GE001", 2)
        ));

        assertThat(res).hasSize(1);
        assertThat(res.get(0).cantidad()).isEqualTo(3);
        assertThat(res.get(0).stockRestante()).isEqualTo(5);
    }

    @Test
    void descontarStockRechazaDesbordamientoEnteroYSumaDeDuplicadosMayorAlStock() {
        assertThatThrownBy(() -> productoService.descontarStock(List.of(
                new MovimientoStockDTO("GE001", Integer.MAX_VALUE),
                new MovimientoStockDTO("ge001", 1)
        )))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("La cantidad total excede el máximo permitido");

        Producto p = producto("GE001", "Strat", "Squier");
        p.setStock(5);
        when(productoRepository.findById("GE001")).thenReturn(Optional.of(p));

        assertThatThrownBy(() -> productoService.descontarStock(List.of(
                new MovimientoStockDTO("ge001", 2),
                new MovimientoStockDTO("GE001", 4)
        )))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("Stock insuficiente para GE001: quedan 5");
    }

    @Test
    void restaurarStockValidaErroresDeEntradaYProductoInexistente() {
        assertThatThrownBy(() -> productoService.restaurarStock(null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> productoService.restaurarStock(List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> productoService.restaurarStock(Collections.singletonList(null)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> productoService.restaurarStock(List.of(new MovimientoStockDTO("   ", 1))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> productoService.restaurarStock(List.of(new MovimientoStockDTO("GE001", 0))))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> productoService.restaurarStock(List.of(new MovimientoStockDTO("GE001", -3))))
                .isInstanceOf(IllegalArgumentException.class);

        when(productoRepository.findById("NO999")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> productoService.restaurarStock(List.of(new MovimientoStockDTO("NO999", 1))))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }
}
