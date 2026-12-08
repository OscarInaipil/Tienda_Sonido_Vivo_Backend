package cl.duoc.sonidovivo.auth;

import static org.assertj.core.api.Assertions.assertThat;

import cl.duoc.sonidovivo.auth.config.UsuariosIniciales;
import cl.duoc.sonidovivo.auth.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.web.client.RestClient;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:h2:mem:auth_test",
                "spring.datasource.driver-class-name=org.h2.Driver",
                "spring.datasource.username=sa",
                "spring.datasource.password=",
                "spring.jpa.hibernate.ddl-auto=create-drop",
                "eureka.client.enabled=false"
        }
)
class MsAuthApplicationTests {

    @LocalServerPort
    private int port;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private UsuariosIniciales usuariosIniciales;

    @Test
    void contextoCargaYSemillaInicialEsIdempotente() {
        assertThat(usuarioRepository.count()).isEqualTo(4);
        assertThat(usuarioRepository.existsByCorreoIgnoreCase("C.PIZARRO@DUOC.CL")).isTrue();
        assertThat(usuarioRepository.findByCorreoIgnoreCase("fsoto2000@gmail.com")).isPresent();

        usuariosIniciales.run();

        assertThat(usuarioRepository.count()).isEqualTo(4);
    }

    @Test
    void openApiNoExponeEndpointInternoDeUsuarios() {
        String openApi = RestClient.create("http://localhost:" + port)
                .get()
                .uri("/v3/api-docs")
                .retrieve()
                .body(String.class);

        assertThat(openApi).contains("/api/v1/auth/login");
        assertThat(openApi).doesNotContain("/interno/");
    }
}
