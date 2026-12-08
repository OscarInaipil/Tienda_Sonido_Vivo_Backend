package cl.duoc.sonidovivo.ventas.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import cl.duoc.sonidovivo.common.excepcion.ConflictoException;
import cl.duoc.sonidovivo.common.excepcion.ServicioNoDisponibleException;
import cl.duoc.sonidovivo.ventas.client.AuthCliente;
import cl.duoc.sonidovivo.ventas.client.CatalogoCliente;
import cl.duoc.sonidovivo.ventas.descuento.CalculadoraDescuento;
import cl.duoc.sonidovivo.ventas.dto.BoletaDTO;
import cl.duoc.sonidovivo.ventas.dto.CompraDTO;
import cl.duoc.sonidovivo.ventas.dto.DireccionDTO;
import cl.duoc.sonidovivo.ventas.dto.ItemCompraDTO;
import cl.duoc.sonidovivo.ventas.dto.ItemStockRespuestaDTO;
import cl.duoc.sonidovivo.ventas.dto.MovimientoStockDTO;
import cl.duoc.sonidovivo.ventas.dto.UsuarioResumenDTO;
import cl.duoc.sonidovivo.ventas.model.Boleta;
import cl.duoc.sonidovivo.ventas.model.DetalleBoleta;
import cl.duoc.sonidovivo.ventas.model.EstadoBoleta;
import cl.duoc.sonidovivo.ventas.repository.BoletaRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class BoletaServiceTest {

    @Mock
    private BoletaRepository boletaRepository;

    @Mock
    private CatalogoCliente catalogoCliente;

    @Mock
    private AuthCliente authCliente;

    private BoletaService boletaService;

    private final DireccionDTO direccion = new DireccionDTO(
            "Av. Pajaritos 3020", "", "Región Metropolitana de Santiago", "Maipú", "");

    @BeforeEach
    void prepararServicio() {
        boletaService = new BoletaService(boletaRepository, catalogoCliente, authCliente, new CalculadoraDescuento());
    }

    @AfterEach
    void limpiarContextoSeguridad() {
        SecurityContextHolder.clearContext();
    }

    private UsuarioResumenDTO cliente(String correo, String rol) {
        return new UsuarioResumenDTO(
                "213334441", "Fernanda", "Soto Lagos", correo, rol,
                "Región Metropolitana de Santiago", "Maipú", "Av. Pajaritos 3020", LocalDate.of(2000, 5, 10));
    }

    private void prepararClientePorDefecto() {
        when(authCliente.obtenerPorCorreo("fsoto2000@gmail.com"))
                .thenReturn(cliente("fsoto2000@gmail.com", "CLIENTE"));
    }

    private void guardarDevuelveLaMisma() {
        when(boletaRepository.save(any(Boleta.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    private Boleta boletaDe(String correo, EstadoBoleta estado) {
        Boleta b = new Boleta();
        b.setNumero(1L);
        b.setFecha(LocalDateTime.now());
        b.setEstado(estado);
        b.setUsuarioRun("213334441");
        b.setUsuarioNombre("Fernanda Soto Lagos");
        b.setUsuarioCorreo(correo);
        b.setSubtotal(100000);
        b.setDescuento(0);
        b.setDespacho(0);
        b.setTotal(100000);
        b.setCalle("Calle 1");
        b.setRegion("RM");
        b.setComuna("Maipú");
        return b;
    }

    private void autenticarEnContexto(String correo, String rol) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        correo, null, List.of(new SimpleGrantedAuthority("ROLE_" + rol))));
    }

    @Test
    void siFaltaStockNoSeGuardaNada() {
        prepararClientePorDefecto();
        when(catalogoCliente.descontarStock(anyList()))
                .thenThrow(new ConflictoException("Stock insuficiente para GA001: quedan 1"));

        CompraDTO compra = new CompraDTO(List.of(new ItemCompraDTO("GA001", 2)), null, direccion);

        assertThatThrownBy(() -> boletaService.crearCompra("fsoto2000@gmail.com", compra))
                .isInstanceOf(ConflictoException.class)
                .hasMessageContaining("Stock insuficiente");
        verify(boletaRepository, never()).save(any());
    }

    @Test
    void aplicaElCuponYCobraDespacho() {
        prepararClientePorDefecto();
        when(catalogoCliente.descontarStock(List.of(new MovimientoStockDTO("GA001", 1))))
                .thenReturn(List.of(new ItemStockRespuestaDTO("GA001", "Producto GA001", "Guitarras Acústicas", 100000, 1, 4)));
        guardarDevuelveLaMisma();

        BoletaDTO boleta = boletaService.crearCompra("fsoto2000@gmail.com",
                new CompraDTO(List.of(new ItemCompraDTO("ga001", 1)), "sonidovivo10", direccion));

        assertThat(boleta.subtotal()).isEqualTo(100000);
        assertThat(boleta.descuento()).isEqualTo(10000);
        assertThat(boleta.despacho()).isEqualTo(4990);
        assertThat(boleta.total()).isEqualTo(94990);
        assertThat(boleta.cupon()).isEqualTo("SONIDOVIVO10");
    }

    @Test
    void elDespachoEsGratisSobre150000YDescuentaElStock() {
        prepararClientePorDefecto();
        List<MovimientoStockDTO> movimientos = List.of(new MovimientoStockDTO("TE001", 2));
        when(catalogoCliente.descontarStock(movimientos))
                .thenReturn(List.of(new ItemStockRespuestaDTO("TE001", "Producto TE001", "Teclados", 100000, 2, 3)));
        guardarDevuelveLaMisma();

        BoletaDTO boleta = boletaService.crearCompra("fsoto2000@gmail.com",
                new CompraDTO(List.of(new ItemCompraDTO("TE001", 2)), null, direccion));

        assertThat(boleta.despacho()).isZero();
        assertThat(boleta.total()).isEqualTo(200000);
        assertThat(boleta.estado()).isEqualTo("PAGADA");
        verify(catalogoCliente).descontarStock(movimientos);
    }

    @Test
    void usaElPrecioDeOfertaDelProducto() {
        prepararClientePorDefecto();
        when(catalogoCliente.descontarStock(List.of(new MovimientoStockDTO("BA001", 1))))
                .thenReturn(List.of(new ItemStockRespuestaDTO("BA001", "Producto BA001", "Bajos", 212490, 1, 2)));
        guardarDevuelveLaMisma();

        BoletaDTO boleta = boletaService.crearCompra("fsoto2000@gmail.com",
                new CompraDTO(List.of(new ItemCompraDTO("BA001", 1)), null, direccion));

        assertThat(boleta.detalles().get(0).precioUnitario()).isEqualTo(212490);
    }

    @Test
    void rechazaUnCuponQueNoExisteAntesDeDescontarStock() {
        prepararClientePorDefecto();

        assertThatThrownBy(() -> boletaService.crearCompra("fsoto2000@gmail.com",
                new CompraDTO(List.of(new ItemCompraDTO("GA001", 1)), "GRATIS100", direccion)))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(catalogoCliente);
        verify(boletaRepository, never()).save(any());
    }

    @Test
    void siFallaGuardadoLocalCompensaRestaurandoStock() {
        prepararClientePorDefecto();
        List<MovimientoStockDTO> movimientos = List.of(new MovimientoStockDTO("GA001", 2));
        when(catalogoCliente.descontarStock(movimientos))
                .thenReturn(List.of(new ItemStockRespuestaDTO("GA001", "Guitarra", "Guitarras", 100000, 2, 3)));
        when(boletaRepository.save(any(Boleta.class)))
                .thenThrow(new IllegalStateException("Error al persistir en MySQL"));

        assertThatThrownBy(() -> boletaService.crearCompra("fsoto2000@gmail.com",
                new CompraDTO(List.of(new ItemCompraDTO("GA001", 2)), null, direccion)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Error al persistir en MySQL");

        verify(catalogoCliente).restaurarStock(movimientos);
    }

    @Test
    void siFallaGuardadoLocalYCompensacionPropagaErrorOriginal() {
        prepararClientePorDefecto();
        List<MovimientoStockDTO> movimientos = List.of(new MovimientoStockDTO("GA001", 1));
        when(catalogoCliente.descontarStock(movimientos))
                .thenReturn(List.of(new ItemStockRespuestaDTO("GA001", "Guitarra", "Guitarras", 100000, 1, 4)));
        when(boletaRepository.save(any(Boleta.class)))
                .thenThrow(new IllegalStateException("Error local"));
        doThrow(new ServicioNoDisponibleException("Catálogo caído"))
                .when(catalogoCliente).restaurarStock(movimientos);

        assertThatThrownBy(() -> boletaService.crearCompra("fsoto2000@gmail.com",
                new CompraDTO(List.of(new ItemCompraDTO("GA001", 1)), null, direccion)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Error local");
    }

    @Test
    void anularDevuelveElStock() {
        Boleta guardada = boletaDe("fsoto2000@gmail.com", EstadoBoleta.PAGADA);
        DetalleBoleta detalle = new DetalleBoleta();
        detalle.setProductoCodigo("GA001");
        detalle.setProductoNombre("Producto GA001");
        detalle.setCantidad(3);
        detalle.setPrecioUnitario(100000);
        detalle.setSubtotal(300000);
        guardada.agregarDetalle(detalle);
        when(boletaRepository.findById(1L)).thenReturn(Optional.of(guardada));
        guardarDevuelveLaMisma();

        BoletaDTO anulada = boletaService.anular(1L);

        assertThat(anulada.estado()).isEqualTo("ANULADA");
        verify(catalogoCliente).restaurarStock(List.of(new MovimientoStockDTO("GA001", 3)));
    }

    @Test
    void anularSinDetallesOmiteRestaurarStockEnCatalogo() {
        Boleta guardada = boletaDe("fsoto2000@gmail.com", EstadoBoleta.PAGADA);
        when(boletaRepository.findById(1L)).thenReturn(Optional.of(guardada));
        guardarDevuelveLaMisma();

        BoletaDTO anulada = boletaService.anular(1L);

        assertThat(anulada.estado()).isEqualTo("ANULADA");
        verify(catalogoCliente, never()).restaurarStock(anyList());
    }

    @Test
    void obtenerPermiteAClienteVerSuPropiaBoletaConResilienciaEnSecurityContext() {
        autenticarEnContexto("fsoto2000@gmail.com", "CLIENTE");
        when(boletaRepository.findById(1L)).thenReturn(Optional.of(boletaDe("fsoto2000@gmail.com", EstadoBoleta.PAGADA)));

        BoletaDTO dto = boletaService.obtener(1L, "fsoto2000@gmail.com");

        assertThat(dto.numero()).isEqualTo(1L);
        verifyNoInteractions(authCliente);
    }

    @Test
    void obtenerRechazaAClienteVerBoletaAjenaConResilienciaYSinContexto() {
        Boleta boletaAjena = boletaDe("otro@gmail.com", EstadoBoleta.PAGADA);
        when(boletaRepository.findById(1L)).thenReturn(Optional.of(boletaAjena));

        autenticarEnContexto("fsoto2000@gmail.com", "CLIENTE");
        assertThatThrownBy(() -> boletaService.obtener(1L, "fsoto2000@gmail.com"))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(authCliente);

        SecurityContextHolder.clearContext();
        prepararClientePorDefecto();
        assertThatThrownBy(() -> boletaService.obtener(1L, "fsoto2000@gmail.com"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void obtenerPermiteAAdminYVendedorVerBoletaAjenaSinLlamarMsAuth() {
        when(boletaRepository.findById(1L)).thenReturn(Optional.of(boletaDe("otro@gmail.com", EstadoBoleta.PAGADA)));

        autenticarEnContexto("admin@duoc.cl", "ADMIN");
        assertThat(boletaService.obtener(1L, "admin@duoc.cl").numero()).isEqualTo(1L);

        autenticarEnContexto("vendedor@duoc.cl", "VENDEDOR");
        assertThat(boletaService.obtener(1L, "vendedor@duoc.cl").numero()).isEqualTo(1L);

        verifyNoInteractions(authCliente);
    }

    @Test
    void obtenerPermiteAAdminPorRespaldoAuthClienteCuandoNoHaySecurityContext() {
        when(authCliente.obtenerPorCorreo("admin@duoc.cl")).thenReturn(cliente("admin@duoc.cl", "ADMIN"));
        when(boletaRepository.findById(1L)).thenReturn(Optional.of(boletaDe("otro@gmail.com", EstadoBoleta.PAGADA)));

        BoletaDTO dto = boletaService.obtener(1L, "admin@duoc.cl");

        assertThat(dto.numero()).isEqualTo(1L);
    }

    @Test
    void crearCompraAgrupaItemsConMismoCodigo() {
        prepararClientePorDefecto();
        List<MovimientoStockDTO> movimientos = List.of(new MovimientoStockDTO("GA001", 5));
        when(catalogoCliente.descontarStock(movimientos))
                .thenReturn(List.of(new ItemStockRespuestaDTO("GA001", "Producto GA001", "Guitarras", 100000, 5, 5)));
        guardarDevuelveLaMisma();

        CompraDTO compra = new CompraDTO(
                List.of(new ItemCompraDTO("GA001", 2), new ItemCompraDTO(" ga001 ", 3)),
                null, direccion);

        BoletaDTO boleta = boletaService.crearCompra("fsoto2000@gmail.com", compra);

        verify(catalogoCliente).descontarStock(movimientos);
        assertThat(boleta.detalles()).hasSize(1);
        assertThat(boleta.detalles().get(0).cantidad()).isEqualTo(5);
        assertThat(boleta.subtotal()).isEqualTo(500000);
    }

    @Test
    void noSePuedeCambiarEstadoDeBoletaEntregadaNiAnulada() {
        Boleta entregada = boletaDe("fsoto2000@gmail.com", EstadoBoleta.ENTREGADA);
        entregada.setNumero(5L);
        when(boletaRepository.findById(5L)).thenReturn(Optional.of(entregada));

        assertThatThrownBy(() -> boletaService.cambiarEstado(5L, "ENVIADA"))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("La boleta 5 ya fue entregada y no se puede modificar");

        Boleta anulada = boletaDe("fsoto2000@gmail.com", EstadoBoleta.ANULADA);
        anulada.setNumero(6L);
        when(boletaRepository.findById(6L)).thenReturn(Optional.of(anulada));

        assertThatThrownBy(() -> boletaService.cambiarEstado(6L, "ENVIADA"))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("La boleta 6 está anulada y no se puede cambiar");
    }

    @Test
    void noSePuedeAnularBoletaEntregadaNiYaAnulada() {
        Boleta entregada = boletaDe("fsoto2000@gmail.com", EstadoBoleta.ENTREGADA);
        entregada.setNumero(5L);
        when(boletaRepository.findById(5L)).thenReturn(Optional.of(entregada));

        assertThatThrownBy(() -> boletaService.anular(5L))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("La boleta 5 ya fue entregada y no se puede modificar");

        Boleta anulada = boletaDe("fsoto2000@gmail.com", EstadoBoleta.ANULADA);
        anulada.setNumero(6L);
        when(boletaRepository.findById(6L)).thenReturn(Optional.of(anulada));

        assertThatThrownBy(() -> boletaService.anular(6L))
                .isInstanceOf(ConflictoException.class)
                .hasMessage("La boleta 6 ya está anulada");
    }

    @Test
    void cambiarEstadoValidoActualizaEstadoYRechazaTextoInvalido() {
        Boleta boleta = boletaDe("fsoto2000@gmail.com", EstadoBoleta.PAGADA);
        boleta.setNumero(3L);
        when(boletaRepository.findById(3L)).thenReturn(Optional.of(boleta));
        guardarDevuelveLaMisma();

        BoletaDTO actualizada = boletaService.cambiarEstado(3L, "enviada");
        assertThat(actualizada.estado()).isEqualTo("ENVIADA");

        assertThatThrownBy(() -> boletaService.cambiarEstado(3L, "DESCONOCIDO"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void propaga503CuandoMsAuthNoEstaDisponible() {
        when(authCliente.obtenerPorCorreo("fsoto2000@gmail.com"))
                .thenThrow(new ServicioNoDisponibleException("El servicio de autenticación no está disponible en este momento"));

        CompraDTO compra = new CompraDTO(List.of(new ItemCompraDTO("GA001", 1)), null, direccion);

        assertThatThrownBy(() -> boletaService.crearCompra("fsoto2000@gmail.com", compra))
                .isInstanceOf(ServicioNoDisponibleException.class);
        verify(boletaRepository, never()).save(any());
    }

    @Test
    void propaga503CuandoMsCatalogoNoEstaDisponible() {
        prepararClientePorDefecto();
        when(catalogoCliente.descontarStock(anyList()))
                .thenThrow(new ServicioNoDisponibleException("El servicio de catálogo no está disponible en este momento"));

        CompraDTO compra = new CompraDTO(List.of(new ItemCompraDTO("GA001", 1)), null, direccion);

        assertThatThrownBy(() -> boletaService.crearCompra("fsoto2000@gmail.com", compra))
                .isInstanceOf(ServicioNoDisponibleException.class);
        verify(boletaRepository, never()).save(any());
    }
}
