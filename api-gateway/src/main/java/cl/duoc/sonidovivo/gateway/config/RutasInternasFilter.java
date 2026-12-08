package cl.duoc.sonidovivo.gateway.config;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import org.springframework.web.util.UriUtils;
import reactor.core.publisher.Mono;

@Component
public class RutasInternasFilter implements WebFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String ruta = exchange.getRequest().getPath().value();
        String rutaRaw = exchange.getRequest().getURI().getRawPath();
        if (esRutaInterna(ruta) || esRutaInterna(rutaRaw)) {
            var response = exchange.getResponse();
            response.setStatusCode(HttpStatus.FORBIDDEN);
            response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
            String rutaLimpia = ruta != null ? ruta.replace("\"", "") : "";
            String json = "{\"status\":403,\"error\":\"Prohibido\",\"mensaje\":\"Ruta interna no accesible desde el gateway\",\"ruta\":\""
                    + rutaLimpia + "\"}";
            DataBuffer buffer = response.bufferFactory().wrap(json.getBytes(StandardCharsets.UTF_8));
            return response.writeWith(Mono.just(buffer));
        }
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }

    private boolean esRutaInterna(String ruta) {
        if (ruta == null) {
            return false;
        }
        String decodificada;
        try {
            decodificada = UriUtils.decode(ruta, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return true;
        }
        String normalizada = decodificada.replaceAll("/+", "/").toLowerCase(Locale.ROOT);
        return normalizada.equals("/api/v1/productos/interno")
                || normalizada.startsWith("/api/v1/productos/interno/")
                || normalizada.equals("/api/v1/usuarios/interno")
                || normalizada.startsWith("/api/v1/usuarios/interno/");
    }
}
