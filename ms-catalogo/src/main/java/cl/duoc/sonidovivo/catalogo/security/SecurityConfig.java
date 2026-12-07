package cl.duoc.sonidovivo.catalogo.security;

import cl.duoc.sonidovivo.common.seguridad.JwtBaseService;
import cl.duoc.sonidovivo.common.seguridad.JwtStatelessFilter;
import cl.duoc.sonidovivo.common.seguridad.RespuestaSeguridadUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public JwtBaseService jwtBaseService(@Value("${app.jwt.secreto}") String secreto) {
        return new JwtBaseService(secreto);
    }

    @Bean
    public SecurityFilterChain filtros(HttpSecurity http, JwtBaseService jwtBaseService) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(rutas -> rutas
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**", "/error").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/productos/interno/descontar-stock", "/api/v1/productos/interno/restaurar-stock").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/productos/criticos").hasAnyRole("ADMIN", "VENDEDOR")
                        .requestMatchers(HttpMethod.GET, "/api/v1/estado", "/api/v1/productos/**", "/api/v2/productos/**", "/api/v1/categorias/**").permitAll()
                        .requestMatchers("/api/v1/productos/**", "/api/v2/productos/**", "/api/v1/categorias/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .exceptionHandling(errores -> errores
                        .authenticationEntryPoint((request, response, ex) ->
                                RespuestaSeguridadUtil.escribirError(response, 401, "No autorizado",
                                        "Debe iniciar sesión o el token no es válido", request.getRequestURI()))
                        .accessDeniedHandler((request, response, ex) ->
                                RespuestaSeguridadUtil.escribirError(response, 403, "Prohibido",
                                        "No tiene permisos para esta acción", request.getRequestURI())))
                .addFilterBefore(new JwtStatelessFilter(jwtBaseService),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
