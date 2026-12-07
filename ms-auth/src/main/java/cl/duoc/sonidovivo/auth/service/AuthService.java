package cl.duoc.sonidovivo.auth.service;

import cl.duoc.sonidovivo.auth.dto.AuthRespuesta;
import cl.duoc.sonidovivo.auth.dto.LoginDTO;
import cl.duoc.sonidovivo.auth.dto.RefreshDTO;
import cl.duoc.sonidovivo.auth.dto.UsuarioDTO;
import cl.duoc.sonidovivo.auth.dto.UsuarioFormDTO;
import cl.duoc.sonidovivo.auth.model.Usuario;
import cl.duoc.sonidovivo.auth.repository.UsuarioRepository;
import cl.duoc.sonidovivo.auth.security.JwtService;
import cl.duoc.sonidovivo.common.excepcion.CredencialesInvalidasException;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UsuarioRepository usuarioRepository;
    private final UsuarioService usuarioService;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UsuarioRepository usuarioRepository, UsuarioService usuarioService,
                       JwtService jwtService, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.usuarioService = usuarioService;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public AuthRespuesta login(LoginDTO dto) {
        Optional<Usuario> encontrado = usuarioRepository.findByCorreoIgnoreCase(dto.correo().trim());
        if (encontrado.isEmpty() || !passwordEncoder.matches(dto.password(), encontrado.get().getPassword())) {
            throw new CredencialesInvalidasException("Correo o contraseña incorrectos");
        }
        return crearRespuesta(encontrado.get());
    }

    @Transactional
    public AuthRespuesta registro(UsuarioFormDTO dto) {
        Usuario nuevo = usuarioService.registrar(dto);
        return crearRespuesta(nuevo);
    }

    @Transactional(readOnly = true)
    public AuthRespuesta refresh(RefreshDTO dto) {
        if (!jwtService.esRefreshToken(dto.refreshToken())) {
            throw new CredencialesInvalidasException("El refresh token no es válido o ya venció");
        }
        String correo = jwtService.obtenerCorreo(dto.refreshToken());
        Usuario usuario = usuarioRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new CredencialesInvalidasException("El usuario del token ya no existe"));
        return crearRespuesta(usuario);
    }

    private AuthRespuesta crearRespuesta(Usuario usuario) {
        String token = jwtService.generarToken(usuario);
        String refreshToken = jwtService.generarRefreshToken(usuario);
        return new AuthRespuesta(token, refreshToken, UsuarioDTO.desde(usuario));
    }
}
