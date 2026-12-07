package cl.duoc.sonidovivo.catalogo.dto;

import java.util.List;

public record PaginaDTO<T>(List<T> contenido, int pagina, int totalPaginas, long totalElementos) {
}
