package cl.duoc.sonidovivo.catalogo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.sonidovivo.catalogo.dto.CategoriaDTO;
import cl.duoc.sonidovivo.catalogo.model.Categoria;
import cl.duoc.sonidovivo.catalogo.repository.CategoriaRepository;
import cl.duoc.sonidovivo.catalogo.repository.ProductoRepository;
import cl.duoc.sonidovivo.common.excepcion.ConflictoException;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CategoriaServiceTest {

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private CategoriaService categoriaService;

    @Test
    void noSePuedeEliminarUnaCategoriaConProductos() {
        Categoria bajos = new Categoria("Bajos Eléctricos");
        bajos.setId(3L);
        when(categoriaRepository.findById(3L)).thenReturn(Optional.of(bajos));
        when(productoRepository.existsByCategoriaId(3L)).thenReturn(true);

        assertThatThrownBy(() -> categoriaService.eliminar(3L)).isInstanceOf(ConflictoException.class);
        verify(categoriaRepository, never()).deleteById(any());
    }

    @Test
    void noSePuedeCrearUnaCategoriaRepetida() {
        when(categoriaRepository.existsByNombreIgnoreCase("Baterías")).thenReturn(true);

        assertThatThrownBy(() -> categoriaService.crear(new CategoriaDTO(null, " Baterías ")))
                .isInstanceOf(ConflictoException.class);
    }

    @Test
    void obtenerCalculaCantidadDeProductos() {
        Categoria c = new Categoria("Guitarras");
        c.setId(1L);
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(c));
        when(productoRepository.countByCategoriaId(1L)).thenReturn(4L);

        CategoriaDTO dto = categoriaService.obtener(1L);

        assertThat(dto.cantidadProductos()).isEqualTo(4);
    }

    @Test
    void listarDevuelveTodasConSuCantidadDeProductos() {
        Categoria c1 = new Categoria("Guitarras");
        c1.setId(1L);
        Categoria c2 = new Categoria("Bajos");
        c2.setId(2L);
        when(categoriaRepository.findAll()).thenReturn(List.of(c1, c2));
        when(productoRepository.countByCategoriaId(1L)).thenReturn(5L);
        when(productoRepository.countByCategoriaId(2L)).thenReturn(3L);

        List<CategoriaDTO> lista = categoriaService.listar();

        assertThat(lista).hasSize(2);
        assertThat(lista.get(0).cantidadProductos()).isEqualTo(5);
        assertThat(lista.get(1).cantidadProductos()).isEqualTo(3);
    }

    @Test
    void actualizarPermiteMismoNombreYRechazaDuplicadoDeOtraCategoria() {
        Categoria actual = new Categoria("Guitarras");
        actual.setId(1L);
        Categoria otra = new Categoria("Bajos");
        otra.setId(2L);

        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(actual));
        when(categoriaRepository.findByNombreIgnoreCase("Guitarras")).thenReturn(Optional.of(actual));
        when(categoriaRepository.save(any(Categoria.class))).thenAnswer(inv -> inv.getArgument(0));
        when(productoRepository.countByCategoriaId(1L)).thenReturn(2L);

        CategoriaDTO mismo = categoriaService.actualizar(1L, new CategoriaDTO(1L, " Guitarras "));
        assertThat(mismo.nombre()).isEqualTo("Guitarras");

        when(categoriaRepository.findByNombreIgnoreCase("Bajos")).thenReturn(Optional.of(otra));
        assertThatThrownBy(() -> categoriaService.actualizar(1L, new CategoriaDTO(1L, "Bajos")))
                .isInstanceOf(ConflictoException.class);
    }

    @Test
    void eliminarSinProductosBorraLaCategoria() {
        Categoria c = new Categoria("Vacía");
        c.setId(9L);
        when(categoriaRepository.findById(9L)).thenReturn(Optional.of(c));
        when(productoRepository.existsByCategoriaId(9L)).thenReturn(false);

        categoriaService.eliminar(9L);

        verify(categoriaRepository).deleteById(9L);
    }
}
