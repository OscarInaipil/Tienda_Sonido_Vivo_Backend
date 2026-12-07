package cl.duoc.sonidovivo.auth.service;

import cl.duoc.sonidovivo.auth.dto.UsuarioDTO;
import cl.duoc.sonidovivo.auth.dto.UsuarioFormDTO;
import cl.duoc.sonidovivo.auth.model.Rol;
import cl.duoc.sonidovivo.auth.model.Usuario;
import cl.duoc.sonidovivo.auth.repository.UsuarioRepository;
import cl.duoc.sonidovivo.auth.validacion.ValidadorCorreo;
import cl.duoc.sonidovivo.auth.validacion.ValidadorRun;
import cl.duoc.sonidovivo.common.excepcion.ConflictoException;
import cl.duoc.sonidovivo.common.excepcion.RecursoNoEncontradoException;
import java.util.List;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final ValidadorRun validadorRun;
    private final ValidadorCorreo validadorCorreo;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder,
                          ValidadorRun validadorRun, ValidadorCorreo validadorCorreo) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.validadorRun = validadorRun;
        this.validadorCorreo = validadorCorreo;
    }

    @Transactional(readOnly = true)
    public List<UsuarioDTO> listar() {
        return usuarioRepository.findAll().stream().map(UsuarioDTO::desde).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioDTO obtener(String run) {
        return UsuarioDTO.desde(buscar(run));
    }

    @Transactional(readOnly = true)
    public UsuarioDTO obtenerPorCorreo(String correo) {
        return UsuarioDTO.desde(buscarPorCorreo(correo));
    }

    @Transactional
    public UsuarioDTO crear(UsuarioFormDTO dto) {
        Rol rol = Rol.CLIENTE;
        if (dto.rol() != null && !dto.rol().isBlank()) {
            rol = convertirRol(dto.rol());
        }
        return UsuarioDTO.desde(guardarNuevo(dto, rol));
    }

    @Transactional
    public Usuario registrar(UsuarioFormDTO dto) {
        return guardarNuevo(dto, Rol.CLIENTE);
    }

    @Transactional
    public UsuarioDTO actualizar(String run, UsuarioFormDTO dto) {
        Usuario usuario = buscar(run);
        copiarDatos(dto, usuario);
        if (dto.rol() != null && !dto.rol().isBlank()) {
            usuario.setRol(convertirRol(dto.rol()));
        }
        return UsuarioDTO.desde(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioDTO actualizarPerfil(String correo, UsuarioFormDTO dto) {
        Usuario usuario = buscarPorCorreo(correo);
        if (!usuario.getCorreo().equalsIgnoreCase(dto.correo().trim())) {
            throw new IllegalArgumentException("El correo no se puede cambiar desde el perfil");
        }
        copiarDatos(dto, usuario);
        return UsuarioDTO.desde(usuarioRepository.save(usuario));
    }

    @Transactional
    public void eliminar(String run, String correoDelAdmin) {
        Usuario usuario = buscar(run);
        if (usuario.getCorreo().equalsIgnoreCase(correoDelAdmin)) {
            throw new ConflictoException("No puede eliminar su propia cuenta");
        }
        usuarioRepository.delete(usuario);
    }

    public Usuario buscarPorCorreo(String correo) {
        return usuarioRepository.findByCorreoIgnoreCase(correo.trim())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un usuario con el correo " + correo));
    }

    private Usuario buscar(String run) {
        String limpio = validadorRun.limpiar(run);
        return usuarioRepository.findById(limpio)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el usuario con RUN " + limpio));
    }

    private Usuario guardarNuevo(UsuarioFormDTO dto, Rol rol) {
        if (dto.run() == null || dto.run().isBlank()) {
            throw new IllegalArgumentException("El RUN es obligatorio");
        }
        String run = validadorRun.limpiar(dto.run());
        if (!validadorRun.esValido(run)) {
            throw new IllegalArgumentException("El RUN " + run + " no es válido");
        }
        if (usuarioRepository.existsById(run)) {
            throw new ConflictoException("Ya existe un usuario con el RUN " + run);
        }
        if (dto.password() == null || dto.password().isBlank()) {
            throw new IllegalArgumentException("La contraseña es obligatoria");
        }
        Usuario usuario = new Usuario();
        usuario.setRun(run);
        usuario.setRol(rol);
        copiarDatos(dto, usuario);
        return usuarioRepository.save(usuario);
    }

    private void copiarDatos(UsuarioFormDTO dto, Usuario usuario) {
        String correo = validadorCorreo.normalizar(dto.correo());
        if (!validadorCorreo.esValido(correo)) {
            throw new IllegalArgumentException(validadorCorreo.mensajeError());
        }
        if (!correo.equalsIgnoreCase(usuario.getCorreo()) && usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            throw new ConflictoException("Ya existe un usuario con el correo " + correo);
        }
        usuario.setCorreo(correo);
        usuario.setNombre(dto.nombre().trim());
        usuario.setApellidos(dto.apellidos().trim());
        if (dto.region() != null) {
            usuario.setRegion(dto.region());
        }
        if (dto.comuna() != null) {
            usuario.setComuna(dto.comuna());
        }
        if (dto.direccion() != null) {
            usuario.setDireccion(dto.direccion());
        }
        if (dto.nacimiento() != null) {
            usuario.setFechaNacimiento(dto.nacimiento());
        }
        if (dto.password() != null && !dto.password().isBlank()) {
            if (dto.password().length() < 4 || dto.password().length() > 10) {
                throw new IllegalArgumentException("La contraseña debe tener entre 4 y 10 caracteres");
            }
            usuario.setPassword(passwordEncoder.encode(dto.password()));
        }
    }

    private Rol convertirRol(String texto) {
        try {
            return Rol.valueOf(texto.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("El rol debe ser ADMIN, VENDEDOR o CLIENTE");
        }
    }
}
