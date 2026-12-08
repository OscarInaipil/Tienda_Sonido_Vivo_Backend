package cl.duoc.sonidovivo.ventas.service;

import cl.duoc.sonidovivo.common.excepcion.ConflictoException;
import cl.duoc.sonidovivo.common.excepcion.RecursoNoEncontradoException;
import cl.duoc.sonidovivo.ventas.client.AuthCliente;
import cl.duoc.sonidovivo.ventas.client.CatalogoCliente;
import cl.duoc.sonidovivo.ventas.descuento.CalculadoraDescuento;
import cl.duoc.sonidovivo.ventas.dto.BoletaDTO;
import cl.duoc.sonidovivo.ventas.dto.CompraDTO;
import cl.duoc.sonidovivo.ventas.dto.ItemCompraDTO;
import cl.duoc.sonidovivo.ventas.dto.ItemStockRespuestaDTO;
import cl.duoc.sonidovivo.ventas.dto.MovimientoStockDTO;
import cl.duoc.sonidovivo.ventas.dto.UsuarioResumenDTO;
import cl.duoc.sonidovivo.ventas.model.Boleta;
import cl.duoc.sonidovivo.ventas.model.DetalleBoleta;
import cl.duoc.sonidovivo.ventas.model.EstadoBoleta;
import cl.duoc.sonidovivo.ventas.repository.BoletaRepository;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BoletaService {

    private final BoletaRepository boletaRepository;
    private final CatalogoCliente catalogoCliente;
    private final AuthCliente authCliente;
    private final CalculadoraDescuento calculadoraDescuento;

    public BoletaService(BoletaRepository boletaRepository,
                         CatalogoCliente catalogoCliente,
                         AuthCliente authCliente,
                         CalculadoraDescuento calculadoraDescuento) {
        this.boletaRepository = boletaRepository;
        this.catalogoCliente = catalogoCliente;
        this.authCliente = authCliente;
        this.calculadoraDescuento = calculadoraDescuento;
    }

    @Transactional
    public BoletaDTO crearCompra(String correoCliente, CompraDTO compra) {
        UsuarioResumenDTO cliente = authCliente.obtenerPorCorreo(correoCliente);
        String cupon = calculadoraDescuento.validarCupon(compra.cupon());

        LinkedHashMap<String, Integer> agrupados = new LinkedHashMap<>();
        for (ItemCompraDTO item : compra.items()) {
            String codigo = item.codigo().trim().toUpperCase(Locale.ROOT);
            agrupados.put(codigo, agrupados.getOrDefault(codigo, 0) + item.cantidad());
        }

        List<MovimientoStockDTO> movimientos = agrupados.entrySet().stream()
                .map(entry -> new MovimientoStockDTO(entry.getKey(), entry.getValue()))
                .toList();

        List<ItemStockRespuestaDTO> itemsDescontados = catalogoCliente.descontarStock(movimientos);

        Boleta boleta = new Boleta();
        boleta.setFecha(LocalDateTime.now());
        boleta.setEstado(EstadoBoleta.PAGADA);
        boleta.setUsuarioRun(cliente.run());
        boleta.setUsuarioNombre(cliente.nombreCompleto());
        boleta.setUsuarioCorreo(cliente.correo());
        boleta.setCupon(cupon);
        boleta.setCalle(compra.direccion().calle());
        boleta.setDepto(compra.direccion().depto());
        boleta.setRegion(compra.direccion().region());
        boleta.setComuna(compra.direccion().comuna());
        boleta.setIndicaciones(compra.direccion().indicaciones());

        int subtotal = 0;
        for (ItemStockRespuestaDTO item : itemsDescontados) {
            int subtotalDetalle = item.precioUnitario() * item.cantidad();
            DetalleBoleta detalle = new DetalleBoleta();
            detalle.setProductoCodigo(item.codigo());
            detalle.setProductoNombre(item.nombre());
            detalle.setCategoriaNombre(item.categoria());
            detalle.setCantidad(item.cantidad());
            detalle.setPrecioUnitario(item.precioUnitario());
            detalle.setSubtotal(subtotalDetalle);
            boleta.agregarDetalle(detalle);
            subtotal += subtotalDetalle;
        }

        int descuento = calculadoraDescuento.calcularDescuento(cupon, subtotal);
        int despacho = calculadoraDescuento.calcularDespacho(subtotal);
        boleta.aplicarTotales(subtotal, descuento, despacho);

        try {
            return BoletaDTO.desde(boletaRepository.save(boleta));
        } catch (RuntimeException ex) {
            try {
                catalogoCliente.restaurarStock(movimientos);
            } catch (RuntimeException ignored) {
            }
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public List<BoletaDTO> listar() {
        return boletaRepository.findAllByOrderByFechaDesc().stream()
                .map(BoletaDTO::desde)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BoletaDTO> misCompras(String correoCliente) {
        return boletaRepository.findByUsuarioCorreoIgnoreCaseOrderByFechaDesc(correoCliente).stream()
                .map(BoletaDTO::desde)
                .toList();
    }

    @Transactional(readOnly = true)
    public BoletaDTO obtener(Long numero) {
        return obtener(numero, null);
    }

    @Transactional(readOnly = true)
    public BoletaDTO obtener(Long numero, String correo) {
        if (correo == null) {
            return BoletaDTO.desde(buscar(numero));
        }
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            boolean esAdminOVendedor = auth.getAuthorities().stream()
                    .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()) || "ROLE_VENDEDOR".equals(a.getAuthority()));
            boolean esCliente = !esAdminOVendedor && auth.getAuthorities().stream()
                    .anyMatch(a -> "ROLE_CLIENTE".equals(a.getAuthority()));
            return obtener(numero, correo, esCliente);
        }
        Boleta boleta = buscar(numero);
        if (!boleta.getUsuarioCorreo().equalsIgnoreCase(correo)) {
            UsuarioResumenDTO solicitante = authCliente.obtenerPorCorreo(correo);
            if (solicitante != null && "CLIENTE".equalsIgnoreCase(solicitante.rol())) {
                throw new AccessDeniedException("No tiene permisos para ver esta boleta");
            }
        }
        return BoletaDTO.desde(boleta);
    }

    @Transactional(readOnly = true)
    public BoletaDTO obtener(Long numero, String correo, boolean esCliente) {
        Boleta boleta = buscar(numero);
        if (correo != null && esCliente) {
            if (!boleta.getUsuarioCorreo().equalsIgnoreCase(correo)) {
                throw new AccessDeniedException("No tiene permisos para ver esta boleta");
            }
        }
        return BoletaDTO.desde(boleta);
    }

    @Transactional
    public BoletaDTO cambiarEstado(Long numero, String nuevoEstado) {
        Boleta boleta = buscar(numero);
        if (boleta.estaEntregada()) {
            throw new ConflictoException("La boleta " + numero + " ya fue entregada y no se puede modificar");
        }
        EstadoBoleta estado = convertirEstado(nuevoEstado);
        if (estado == EstadoBoleta.ANULADA) {
            return anular(numero);
        }
        if (boleta.getEstado() == EstadoBoleta.ANULADA) {
            throw new ConflictoException("La boleta " + numero + " está anulada y no se puede cambiar");
        }
        boleta.setEstado(estado);
        return BoletaDTO.desde(boletaRepository.save(boleta));
    }

    @Transactional
    public BoletaDTO anular(Long numero) {
        Boleta boleta = buscar(numero);
        if (boleta.estaEntregada()) {
            throw new ConflictoException("La boleta " + numero + " ya fue entregada y no se puede modificar");
        }
        if (boleta.getEstado() == EstadoBoleta.ANULADA) {
            throw new ConflictoException("La boleta " + numero + " ya está anulada");
        }
        if (!boleta.getDetalles().isEmpty()) {
            List<MovimientoStockDTO> movimientos = boleta.getDetalles().stream()
                    .map(d -> new MovimientoStockDTO(d.getProductoCodigo(), d.getCantidad()))
                    .toList();
            catalogoCliente.restaurarStock(movimientos);
        }
        boleta.setEstado(EstadoBoleta.ANULADA);
        return BoletaDTO.desde(boletaRepository.save(boleta));
    }

    private Boleta buscar(Long numero) {
        return boletaRepository.findById(numero)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la boleta " + numero));
    }

    private EstadoBoleta convertirEstado(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new IllegalArgumentException("El estado debe ser PAGADA, ENVIADA, ENTREGADA o ANULADA");
        }
        try {
            return EstadoBoleta.valueOf(texto.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("El estado debe ser PAGADA, ENVIADA, ENTREGADA o ANULADA");
        }
    }
}
