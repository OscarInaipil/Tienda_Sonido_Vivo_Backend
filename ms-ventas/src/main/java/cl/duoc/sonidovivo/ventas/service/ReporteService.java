package cl.duoc.sonidovivo.ventas.service;

import cl.duoc.sonidovivo.ventas.client.CatalogoCliente;
import cl.duoc.sonidovivo.ventas.dto.CategoriaCatalogoDTO;
import cl.duoc.sonidovivo.ventas.dto.ProductoCatalogoDTO;
import cl.duoc.sonidovivo.ventas.dto.ResumenDTO;
import cl.duoc.sonidovivo.ventas.model.Boleta;
import cl.duoc.sonidovivo.ventas.model.DetalleBoleta;
import cl.duoc.sonidovivo.ventas.model.EstadoBoleta;
import cl.duoc.sonidovivo.ventas.repository.BoletaRepository;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReporteService {

    private final BoletaRepository boletaRepository;
    private final CatalogoCliente catalogoCliente;

    public ReporteService(BoletaRepository boletaRepository, CatalogoCliente catalogoCliente) {
        this.boletaRepository = boletaRepository;
        this.catalogoCliente = catalogoCliente;
    }

    @Transactional(readOnly = true)
    public ResumenDTO generarResumen() {
        List<Boleta> boletasValidas = boletaRepository.findAll().stream()
                .filter(b -> b.getEstado() != EstadoBoleta.ANULADA)
                .toList();

        long totalVentas = boletasValidas.stream()
                .mapToLong(b -> b.getTotal() != null ? b.getTotal() : 0L)
                .sum();

        long comprasPagadas = boletasValidas.size();

        long ticketPromedio = comprasPagadas > 0
                ? Math.round((double) totalVentas / comprasPagadas)
                : 0L;

        Map<String, Long> ventasPorCategoria = new LinkedHashMap<>();
        Map<String, Long> vendidosPorProducto = new HashMap<>();

        for (Boleta boleta : boletasValidas) {
            for (DetalleBoleta detalle : boleta.getDetalles()) {
                String nombreProd = detalle.getProductoNombre();
                String nombreCat = (detalle.getCategoriaNombre() != null && !detalle.getCategoriaNombre().isBlank())
                        ? detalle.getCategoriaNombre()
                        : "Otros";

                long subtotal = detalle.getSubtotal() != null ? detalle.getSubtotal() : 0L;
                long cant = detalle.getCantidad() != null ? detalle.getCantidad() : 0L;

                ventasPorCategoria.put(nombreCat, ventasPorCategoria.getOrDefault(nombreCat, 0L) + subtotal);
                vendidosPorProducto.put(nombreProd, vendidosPorProducto.getOrDefault(nombreProd, 0L) + cant);
            }
        }

        List<ResumenDTO.ProductoVendido> masVendidos = vendidosPorProducto.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .map(e -> new ResumenDTO.ProductoVendido(e.getKey(), e.getValue()))
                .toList();

        List<CategoriaCatalogoDTO> todasLasCategorias = catalogoCliente.listarCategorias();
        List<ProductoCatalogoDTO> todosLosProductos = catalogoCliente.listarProductos();

        List<ResumenDTO.InventarioCategoria> inventario = todasLasCategorias.stream().map(cat -> {
            List<ProductoCatalogoDTO> deEstaCat = todosLosProductos.stream()
                    .filter(p -> perteneceACategoria(p, cat))
                    .toList();
            int cantidadProductos = deEstaCat.size();
            int unidades = deEstaCat.stream().mapToInt(p -> p.stock() != null ? p.stock() : 0).sum();
            long valor = deEstaCat.stream()
                    .mapToLong(p -> (long) (p.stock() != null ? p.stock() : 0) * (p.precio() != null ? p.precio() : 0))
                    .sum();
            return new ResumenDTO.InventarioCategoria(cat.nombre(), cantidadProductos, unidades, valor);
        }).toList();

        return new ResumenDTO(
                totalVentas,
                comprasPagadas,
                ticketPromedio,
                ventasPorCategoria,
                masVendidos,
                inventario
        );
    }

    private boolean perteneceACategoria(ProductoCatalogoDTO producto, CategoriaCatalogoDTO categoria) {
        if (producto.categoriaId() != null && categoria.id() != null) {
            return producto.categoriaId().equals(categoria.id());
        }
        return producto.categoria() != null
                && categoria.nombre() != null
                && producto.categoria().equalsIgnoreCase(categoria.nombre());
    }
}
