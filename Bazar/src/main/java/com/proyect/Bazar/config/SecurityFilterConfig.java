package com.proyect.Bazar.config;

import com.proyect.Bazar.security.ApiKeyFilter;
import com.proyect.Bazar.security.JsonErrorWriter;
import com.proyect.Bazar.security.RateLimitFilter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.servlet.filter.OrderedFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.util.StringUtils;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.time.Duration;

/**
 * Arma la cadena de filtros a mano. Tres decisiones acá:
 *
 * 1) Los filtros se registran con FilterRegistrationBean y NO están anotados con
 *    @Component. Si un Filter es un bean de Spring, Boot lo auto-registra en el
 *    contenedor de servlets; si además creás un FilterRegistrationBean, el filtro
 *    queda registrado DOS veces y corre dos veces por request. Instanciarlos acá,
 *    con `new`, es lo que evita ese duplicado y de paso deja el orden explícito.
 *
 * 2) El orden importa y es de afuera hacia adentro:
 *      CorsFilter -> RateLimitFilter -> ApiKeyFilter -> DispatcherServlet
 *    - CORS primero para que TODA respuesta lleve los headers, incluidas las que
 *      cortan los filtros de abajo (si no, un 401 se ve como error de CORS).
 *    - Rate limit antes que API key: si alguien está haciendo fuerza bruta contra
 *      la clave, queremos frenarlo ANTES de gastar comparaciones y, sobre todo,
 *      queremos que el 429 aplique aunque la clave sea inválida. Al revés, un
 *      atacante sin clave nunca tocaría el limitador.
 *
 * 3) Los órdenes se expresan relativos a REQUEST_WRAPPER_FILTER_MAX_ORDER, que es
 *    donde Boot ubica sus propios filtros de infraestructura (encoding, forwarded
 *    headers). Queda claro que los nuestros van después de esos y antes del MVC.
 */
@Configuration
public class SecurityFilterConfig {

    private static final int ORDEN_BASE = OrderedFilter.REQUEST_WRAPPER_FILTER_MAX_ORDER;

    @Value("${app.security.api-key}")
    private String apiKey;

    @Value("${app.ratelimit.read-capacity}")
    private int readCapacity;

    @Value("${app.ratelimit.write-capacity}")
    private int writeCapacity;

    @Value("${app.ratelimit.period}")
    private Duration period;

    @Value("${app.ratelimit.trust-proxy-headers}")
    private boolean trustProxyHeaders;

    /**
     * El @Qualifier no es opcional: Spring MVC registra su propio
     * mvcHandlerMappingIntrospector, que TAMBIÉN implementa CorsConfigurationSource.
     * Sin calificar por nombre, la inyección falla al arrancar por ambigüedad.
     */
    @Bean
    public FilterRegistrationBean<CorsFilter> corsFilterRegistration(
            @Qualifier("corsConfigurationSource") CorsConfigurationSource source) {
        FilterRegistrationBean<CorsFilter> registration =
                new FilterRegistrationBean<>(new CorsFilter(source));
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        registration.setName("corsFilter");
        return registration;
    }

    @Bean
    public FilterRegistrationBean<RateLimitFilter> rateLimitFilterRegistration(JsonErrorWriter errorWriter) {
        RateLimitFilter filter = new RateLimitFilter(
                readCapacity, writeCapacity, period, trustProxyHeaders, errorWriter);

        FilterRegistrationBean<RateLimitFilter> registration = new FilterRegistrationBean<>(filter);
        registration.addUrlPatterns("/*");
        registration.setOrder(ORDEN_BASE + 10);
        registration.setName("rateLimitFilter");
        return registration;
    }

    @Bean
    public FilterRegistrationBean<ApiKeyFilter> apiKeyFilterRegistration(JsonErrorWriter errorWriter) {
        // Falla al arrancar si API_KEY no está definida o quedó en el placeholder.
        // Preferimos que la app no levante antes que exponerla con una clave vacía
        // que valide cualquier cosa: un fallo silencioso acá es un agujero abierto.
        if (!StringUtils.hasText(apiKey) || apiKey.length() < 16) {
            throw new IllegalStateException(
                    "La variable de entorno API_KEY es obligatoria y debe tener al menos 16 caracteres.");
        }

        FilterRegistrationBean<ApiKeyFilter> registration =
                new FilterRegistrationBean<>(new ApiKeyFilter(apiKey, errorWriter));
        registration.addUrlPatterns("/*");
        registration.setOrder(ORDEN_BASE + 20);
        registration.setName("apiKeyFilter");
        return registration;
    }
}
