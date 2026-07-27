package com.proyect.Bazar.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.Duration;
import java.util.List;

/**
 * CORS restringido al origen del frontend, leído de la variable FRONTEND_URL.
 *
 * Por qué no "*":
 *  - Con "*" cualquier página que la víctima tenga abierta puede leer las
 *    respuestas de la API desde su navegador. Para GETs públicos no es grave, pero
 *    el navegador no distingue: la política es por origen, no por endpoint.
 *  - Y "*" es incompatible con allowCredentials(true): si algún día agregás
 *    cookies de sesión, la config con comodín deja de funcionar de golpe.
 *
 * NOTA DE DISEÑO — por qué acá hay un CorsConfigurationSource y no un
 * WebMvcConfigurer.addCorsMappings():
 *
 * addCorsMappings() configura el CORS a nivel Spring MVC, o sea que lo aplica el
 * DispatcherServlet. El problema es que nuestros filtros de API key y rate limit
 * cortan el request ANTES de llegar ahí: un 401 o un 429 saldría sin el header
 * Access-Control-Allow-Origin, y el navegador se lo comería mostrando "CORS error"
 * en vez del 401 real. Desde el front sería imposible distinguir "me falta la API
 * key" de "el servidor está caído".
 *
 * Registrando el CorsFilter primero en la cadena (ver SecurityFilterConfig), los
 * headers se agregan a TODA respuesta, incluidas las que nunca llegan a un
 * controller. Es la misma CorsConfiguration que usaría addCorsMappings, solo que
 * aplicada una capa más afuera.
 */
@Configuration
public class CorsConfig {

    @Value("${app.cors.allowed-origins}")
    private List<String> allowedOrigins;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        // Lista explícita desde FRONTEND_URL (admite varios separados por coma:
        // típicamente el deploy de producción y http://localhost:5173 para desarrollo).
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));

        // Content-Type para el JSON del body y X-API-KEY para las escrituras.
        // Enumerados en vez de "*" para que quede documentado qué manda el front.
        config.setAllowedHeaders(List.of("Content-Type", "X-API-KEY"));

        // Sin esto el JS del front no puede leer estos headers de la respuesta:
        // el navegador solo expone los seis "safelisted" por defecto.
        config.setExposedHeaders(List.of("Location", "Retry-After",
                "X-RateLimit-Limit", "X-RateLimit-Remaining"));

        // No usamos cookies ni Authorization con credenciales: la API key va en un
        // header común. Dejarlo en false evita habilitar el modo con credenciales
        // sin necesitarlo.
        config.setAllowCredentials(false);

        // El navegador cachea el preflight y se ahorra un OPTIONS por cada escritura.
        config.setMaxAge(Duration.ofHours(1));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
