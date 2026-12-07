package cl.duoc.sonidovivo.catalogo.service;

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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;

    public ProductoService(ProductoRepository productoRepository, CategoriaRepository categoriaRepository) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductoDTO> listar(String categoria, String q) {
        List<Producto> productos = tieneTexto(categoria)
                ? productoRepository.findByCategoriaNombreIgnoreCase(categoria.trim())
                : productoRepository.findAll();

        if (tieneTexto(q)) {
            String texto = q.trim().toLowerCase(Locale.ROOT);
            productos = productos.stream().filter(p -> coincide(p, texto)).toList();
        }
        return productos.stream().map(ProductoDTO::desde).toList();
    }

    @Transactional(readOnly = true)
    public PaginaDTO<ProductoDTO> listarPaginado(int pagina, int limite, String categoria, String q) {
        if (pagina < 0) pagina = 0;
        if (limite <= 0) limite = 10;
        List<ProductoDTO> todos = listar(categoria, q);
        int totalElementos = todos.size();
        int totalPaginas = (int) Math.ceil((double) totalElementos / limite);
        int desde = Math.min(pagina * limite, totalElementos);
        int hasta = Math.min(desde + limite, totalElementos);
        List<ProductoDTO> contenido = todos.subList(desde, hasta);
        return new PaginaDTO<>(contenido, pagina, totalPaginas, (long) totalElementos);
    }

    @Transactional(readOnly = true)
    public ProductoDTO obtener(String codigo) {
        return ProductoDTO.desde(buscar(codigo));
    }

    @Transactional(readOnly = true)
    public List<ProductoDTO> ofertas() {
        return productoRepository.findByDescuentoGreaterThan(0).stream().map(ProductoDTO::desde).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductoDTO> criticos() {
        return productoRepository.buscarStockCritico().stream().map(ProductoDTO::desde).toList();
    }

    @Transactional
    public ProductoDTO crear(ProductoDTO dto) {
        if (dto.codigo() == null || dto.codigo().isBlank()) {
            throw new IllegalArgumentException("El código es obligatorio");
        }
        String codigo = normalizarCodigo(dto.codigo());
        if (productoRepository.existsById(codigo)) {
            throw new ConflictoException("Ya existe un producto con el código " + codigo);
        }
        Producto producto = new Producto();
        producto.setCodigo(codigo);
        copiarDatos(dto, producto);
        return ProductoDTO.desde(productoRepository.save(producto));
    }

    @Transactional
    public ProductoDTO actualizar(String codigo, ProductoDTO dto) {
        Producto producto = buscar(codigo);
        copiarDatos(dto, producto);
        return ProductoDTO.desde(productoRepository.save(producto));
    }

    @Transactional
    public void eliminar(String codigo) {
        Producto producto = buscar(codigo);
        productoRepository.delete(producto);
    }

    @Transactional
    public List<ItemStockRespuestaDTO> descontarStock(List<MovimientoStockDTO> items) {
        LinkedHashMap<String, Integer> agrupados = agruparMovimientos(items);
        List<ItemStockRespuestaDTO> respuesta = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : agrupados.entrySet()) {
            Producto producto = buscar(entry.getKey());
            int cantidad = entry.getValue();
            producto.descontarStock(cantidad);
            Producto guardado = productoRepository.save(producto);
            respuesta.add(aRespuestaStock(guardado, cantidad));
        }
        return respuesta;
    }

    @Transactional
    public List<ItemStockRespuestaDTO> restaurarStock(List<MovimientoStockDTO> items) {
        LinkedHashMap<String, Integer> agrupados = agruparMovimientos(items);
        List<ItemStockRespuestaDTO> respuesta = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : agrupados.entrySet()) {
            Producto producto = buscar(entry.getKey());
            int cantidad = entry.getValue();
            producto.restaurarStock(cantidad);
            Producto guardado = productoRepository.save(producto);
            respuesta.add(aRespuestaStock(guardado, cantidad));
        }
        return respuesta;
    }

    private LinkedHashMap<String, Integer> agruparMovimientos(List<MovimientoStockDTO> items) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Debe indicar al menos un producto");
        }
        LinkedHashMap<String, Integer> agrupados = new LinkedHashMap<>();
        for (MovimientoStockDTO item : items) {
            if (item == null) {
                throw new IllegalArgumentException("El item del movimiento no puede ser nulo");
            }
            if (item.codigo() == null || item.codigo().isBlank()) {
                throw new IllegalArgumentException("El código del producto es obligatorio");
            }
            if (item.cantidad() == null || item.cantidad() <= 0) {
                throw new IllegalArgumentException("La cantidad debe ser mayor a 0");
            }
            String codigo = normalizarCodigo(item.codigo());
            try {
                int total = Math.addExact(agrupados.getOrDefault(codigo, 0), item.cantidad());
                agrupados.put(codigo, total);
            } catch (ArithmeticException ex) {
                throw new IllegalArgumentException("La cantidad total excede el máximo permitido");
            }
        }
        return agrupados;
    }

    private ItemStockRespuestaDTO aRespuestaStock(Producto producto, int cantidad) {
        String categoriaNombre = producto.getCategoria() != null ? producto.getCategoria().getNombre() : null;
        return new ItemStockRespuestaDTO(
                producto.getCodigo(),
                producto.getNombre(),
                categoriaNombre,
                producto.precioFinal(),
                cantidad,
                producto.getStock()
        );
    }

    private Producto buscar(String codigo) {
        String limpio = normalizarCodigo(codigo);
        return productoRepository.findById(limpio)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el producto " + limpio));
    }

    private void copiarDatos(ProductoDTO dto, Producto producto) {
        producto.setNombre(dto.nombre().trim());
        producto.setMarca(dto.marca());
        producto.setModelo(dto.modelo());
        producto.setDescripcion(dto.descripcion());
        producto.setPrecio(dto.precio());
        producto.setStock(dto.stock());
        producto.setStockCritico(dto.stockCritico() != null ? dto.stockCritico() : 3);
        producto.setDescuento(dto.descuento() != null ? dto.descuento() : 0);
        producto.setImagen(dto.imagen());
        producto.setCategoria(resolverCategoria(dto));
    }

    private Categoria resolverCategoria(ProductoDTO dto) {
        if (dto.categoriaId() != null) {
            return categoriaRepository.findById(dto.categoriaId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la categoría " + dto.categoriaId()));
        }
        if (tieneTexto(dto.categoria())) {
            return categoriaRepository.findByNombreIgnoreCase(dto.categoria().trim())
                    .orElseThrow(() -> new RecursoNoEncontradoException("No existe la categoría " + dto.categoria()));
        }
        throw new IllegalArgumentException("Debe indicar categoriaId o categoria");
    }

    private static boolean coincide(Producto p, String texto) {
        return contiene(p.getNombre(), texto) || contiene(p.getMarca(), texto)
                || contiene(p.getModelo(), texto) || contiene(p.getCodigo(), texto);
    }

    private static boolean contiene(String valor, String texto) {
        return valor != null && valor.toLowerCase(Locale.ROOT).contains(texto);
    }

    private static boolean tieneTexto(String valor) {
        return valor != null && !valor.isBlank();
    }

    private static String normalizarCodigo(String codigo) {
        return codigo.trim().toUpperCase(Locale.ROOT);
    }
}
