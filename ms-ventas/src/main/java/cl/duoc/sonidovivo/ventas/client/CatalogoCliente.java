package cl.duoc.sonidovivo.ventas.client;

import cl.duoc.sonidovivo.ventas.dto.CategoriaCatalogoDTO;
import cl.duoc.sonidovivo.ventas.dto.ItemStockRespuestaDTO;
import cl.duoc.sonidovivo.ventas.dto.MovimientoStockDTO;
import cl.duoc.sonidovivo.ventas.dto.ProductoCatalogoDTO;
import java.util.List;

public interface CatalogoCliente {

    List<ItemStockRespuestaDTO> descontarStock(List<MovimientoStockDTO> items);

    List<ItemStockRespuestaDTO> restaurarStock(List<MovimientoStockDTO> items);

    List<ProductoCatalogoDTO> listarProductos();

    List<CategoriaCatalogoDTO> listarCategorias();
}
