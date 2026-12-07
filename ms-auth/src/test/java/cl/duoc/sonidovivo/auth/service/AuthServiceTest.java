package cl.duoc.sonidovivo.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import cl.duoc.sonidovivo.auth.dto.AuthRespuesta;
import cl.duoc.sonidovivo.auth.dto.LoginDTO;
import cl.duoc.sonidovivo.auth.dto.RefreshDTO;
import cl.duoc.sonidovivo.auth.dto.UsuarioFormDTO;
import cl.duoc.sonidovivo.auth.model.Rol;
import cl.duoc.sonidovivo.auth.model.Usuario;
import cl.duoc.sonidovivo.auth.repository.UsuarioRepository;
import cl.duoc.sonidovivo.auth.security.JwtService;
import cl.duoc.sonidovivo.common.excepcion.CredencialesInvalidasException;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private UsuarioService usuarioService;

    @Mock
    private JwtService jwtService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private AuthService authService;

    private Usuario usuarioEjemplo() {
        Usuario u = new Usuario();
        u.setRun("190110222");
        u.setNombre("Carla");
        u.setApellidos("Pizarro Muñoz");
        u.setCorreo("c.pizarro@duoc.cl");
        u.setPassword("hash-admin");
        u.setRol(Rol.ADMIN);
        u.setRegion("Región de Valparaíso");
        u.setComuna("Viña del Mar");
        u.setDireccion("Av. San Martín 452");
        u.setFechaNacimiento(LocalDate.of(1994, 3, 12));
        return u;
    }

    @Test
    void loginExitosoDevuelveTokensYUsuario() {
        Usuario u = usuarioEjemplo();
        when(usuarioRepository.findByCorreoIgnoreCase("c.pizarro@duoc.cl")).thenReturn(Optional.of(u));
        when(passwordEncoder.matches("admin123", "hash-admin")).thenReturn(true);
        when(jwtService.generarToken(u)).thenReturn("access-jwt");
        when(jwtService.generarRefreshToken(u)).thenReturn("refresh-jwt");

        AuthRespuesta resp = authService.login(new LoginDTO(" c.pizarro@duoc.cl ", "admin123"));

        assertThat(resp.token()).isEqualTo("access-jwt");
        assertThat(resp.refreshToken()).isEqualTo("refresh-jwt");
        assertThat(resp.usuario().correo()).isEqualTo("c.pizarro@duoc.cl");
        assertThat(resp.usuario().rol()).isEqualTo("ADMIN");
    }

    @Test
    void loginConCorreoDesconocidoOClaveIncorrectaLanza401() {
        when(usuarioRepository.findByCorreoIgnoreCase("nadie@duoc.cl")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> authService.login(new LoginDTO("nadie@duoc.cl", "1234")))
                .isInstanceOf(CredencialesInvalidasException.class);

        Usuario u = usuarioEjemplo();
        when(usuarioRepository.findByCorreoIgnoreCase("c.pizarro@duoc.cl")).thenReturn(Optional.of(u));
        when(passwordEncoder.matches("mala", "hash-admin")).thenReturn(false);
        assertThatThrownBy(() -> authService.login(new LoginDTO("c.pizarro@duoc.cl", "mala")))
                .isInstanceOf(CredencialesInvalidasException.class);
    }

    @Test
    void registroDelegaEnUsuarioServiceYDevuelveTokens() {
        UsuarioFormDTO form = new UsuarioFormDTO("213334441", "Fernanda", "Soto", "fsoto2000@gmail.com",
                "cliente123", null, null, null, null, null);
        Usuario creado = usuarioEjemplo();
        creado.setRun("213334441");
        creado.setCorreo("fsoto2000@gmail.com");
        creado.setRol(Rol.CLIENTE);

        when(usuarioService.registrar(form)).thenReturn(creado);
        when(jwtService.generarToken(creado)).thenReturn("nuevo-access");
        when(jwtService.generarRefreshToken(creado)).thenReturn("nuevo-refresh");

        AuthRespuesta resp = authService.registro(form);

        assertThat(resp.token()).isEqualTo("nuevo-access");
        assertThat(resp.refreshToken()).isEqualTo("nuevo-refresh");
        assertThat(resp.usuario().correo()).isEqualTo("fsoto2000@gmail.com");
    }

    @Test
    void refreshValidoDevuelveTokensNuevos() {
        Usuario u = usuarioEjemplo();
        when(jwtService.esRefreshToken("rt-valido")).thenReturn(true);
        when(jwtService.obtenerCorreo("rt-valido")).thenReturn("c.pizarro@duoc.cl");
        when(usuarioRepository.findByCorreoIgnoreCase("c.pizarro@duoc.cl")).thenReturn(Optional.of(u));
        when(jwtService.generarToken(u)).thenReturn("nuevo-access");
        when(jwtService.generarRefreshToken(u)).thenReturn("nuevo-refresh");

        AuthRespuesta resp = authService.refresh(new RefreshDTO("rt-valido"));

        assertThat(resp.token()).isEqualTo("nuevo-access");
        assertThat(resp.refreshToken()).isEqualTo("nuevo-refresh");
    }

    @Test
    void refreshConTokenDeAccesoOUsuarioEliminadoLanza401() {
        when(jwtService.esRefreshToken("token-acceso")).thenReturn(false);
        assertThatThrownBy(() -> authService.refresh(new RefreshDTO("token-acceso")))
                .isInstanceOf(CredencialesInvalidasException.class);

        when(jwtService.esRefreshToken("rt-borrado")).thenReturn(true);
        when(jwtService.obtenerCorreo("rt-borrado")).thenReturn("borrado@duoc.cl");
        when(usuarioRepository.findByCorreoIgnoreCase("borrado@duoc.cl")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> authService.refresh(new RefreshDTO("rt-borrado")))
                .isInstanceOf(CredencialesInvalidasException.class);
    }
}
