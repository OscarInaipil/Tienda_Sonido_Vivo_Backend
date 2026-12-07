package cl.duoc.sonidovivo.catalogo.service;

import cl.duoc.sonidovivo.catalogo.dto.CategoriaDTO;
import cl.duoc.sonidovivo.catalogo.model.Categoria;
import cl.duoc.sonidovivo.catalogo.repository.CategoriaRepository;
import cl.duoc.sonidovivo.catalogo.repository.ProductoRepository;
import cl.duoc.sonidovivo.common.excepcion.ConflictoException;
import cl.duoc.sonidovivo.common.excepcion.RecursoNoEncontradoException;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    public CategoriaService(CategoriaRepository categoriaRepository, ProductoRepository productoRepository) {
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoriaDTO> listar() {
        return categoriaRepository.findAll().stream().map(this::aDTO).toList();
    }

    @Transactional(readOnly = true)
    public CategoriaDTO obtener(Long id) {
        return aDTO(buscar(id));
    }

    @Transactional
    public CategoriaDTO crear(CategoriaDTO dto) {
        String nombre = dto.nombre().trim();
        if (categoriaRepository.existsByNombreIgnoreCase(nombre)) {
            throw new ConflictoException("Ya existe la categoría " + nombre);
        }
        Categoria guardada = categoriaRepository.save(new Categoria(nombre));
        return aDTO(guardada);
    }

    @Transactional
    public CategoriaDTO actualizar(Long id, CategoriaDTO dto) {
        Categoria categoria = buscar(id);
        String nombre = dto.nombre().trim();
        Optional<Categoria> existente = categoriaRepository.findByNombreIgnoreCase(nombre);
        if (existente.isPresent() && !existente.get().getId().equals(id)) {
            throw new ConflictoException("Ya existe la categoría " + nombre);
        }
        categoria.setNombre(nombre);
        Categoria guardada = categoriaRepository.save(categoria);
        return aDTO(guardada);
    }

    @Transactional
    public void eliminar(Long id) {
        buscar(id);
        if (productoRepository.existsByCategoriaId(id)) {
            throw new ConflictoException("No se puede eliminar: la categoría tiene productos");
        }
        categoriaRepository.deleteById(id);
    }

    private Categoria buscar(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la categoría " + id));
    }

    private CategoriaDTO aDTO(Categoria categoria) {
        int cantidad = (int) productoRepository.countByCategoriaId(categoria.getId());
        return CategoriaDTO.desde(categoria, cantidad);
    }
}
