package com.proyect.Bazar.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Exige el header X-API-KEY en las operaciones de escritura (POST, PUT, PATCH, DELETE).
 * Las lecturas (GET, HEAD) quedan públicas: la API es un portfolio, la idea es que
 * cualquiera pueda consultarla pero nadie pueda ensuciar los datos.
 *
 * Por qué un Filter y no un HandlerInterceptor:
 *  - El Filter es parte de la spec de Servlet y corre antes del DispatcherServlet,
 *    o sea antes de que Spring deserialice el body, valide con @Valid y abra
 *    transacciones. Rechazar un request no autorizado ahí es más barato y evita
 *    que datos no confiables pasen por el binder de Jackson.
 *  - Un Interceptor corre DESPUÉS del HandlerMapping: para ese momento ya se
 *    resolvió el controller y ya se hizo trabajo que no queríamos hacer.
 *  - El Interceptor solo ve requests que Spring MVC mapea a un handler. Un POST
 *    a una ruta inexistente no lo atravesaría; el Filter sí lo ve.
 *  - Y el rate limiter tiene que ir sí o sí en un Filter (queremos frenar
 *    incluso los 404). Tener las dos piezas en la misma capa hace que el orden
 *    entre ellas sea explícito y fácil de razonar.
 *
 * OncePerRequestFilter en vez de implementar Filter directo: garantiza una sola
 * ejecución por request aunque haya FORWARD o ERROR dispatch internos (por ejemplo
 * el forward a /error). Sin eso, la validación correría dos veces y podría
 * responder 401 sobre una respuesta ya empezada.
 */
public class ApiKeyFilter extends OncePerRequestFilter {

    public static final String API_KEY_HEADER = "X-API-KEY";

    private final byte[] expectedApiKey;
    private final JsonErrorWriter errorWriter;

    public ApiKeyFilter(String expectedApiKey, JsonErrorWriter errorWriter) {
        this.expectedApiKey = expectedApiKey.getBytes(StandardCharsets.UTF_8);
        this.errorWriter = errorWriter;
    }

    /**
     * Devolver true saltea el filtro por completo.
     *
     * OPTIONS se deja pasar porque es el preflight de CORS: el navegador lo manda
     * SIN el header X-API-KEY (ahí justamente pregunta si puede mandarlo). Si lo
     * rechazáramos con 401, el POST real nunca se dispararía y desde el front se
     * vería como un error de CORS en vez de un 401.
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        HttpMethod method = HttpMethod.valueOf(request.getMethod());
        return HttpMethod.GET.equals(method)
                || HttpMethod.HEAD.equals(method)
                || HttpMethod.OPTIONS.equals(method);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String provided = request.getHeader(API_KEY_HEADER);

        if (provided == null || provided.isBlank()) {
            // WWW-Authenticate es lo que la RFC 9110 pide junto con un 401.
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "ApiKey header=\"" + API_KEY_HEADER + "\"");
            errorWriter.write(request, response, HttpStatus.UNAUTHORIZED,
                    "Falta el header " + API_KEY_HEADER + ". Las operaciones de escritura requieren autenticación.");
            return;
        }

        if (!matches(provided)) {
            // Mismo mensaje que arriba en cuanto al detalle: no confirmamos si la
            // clave "existe pero está vencida" ni nada que sirva para enumerar.
            errorWriter.write(request, response, HttpStatus.UNAUTHORIZED,
                    "API key inválida.");
            return;
        }

        filterChain.doFilter(request, response);
    }

    /**
     * MessageDigest.isEqual compara en tiempo constante: no corta en el primer byte
     * distinto. Un String.equals() común filtra, por diferencias de microsegundos,
     * cuántos caracteres del prefijo acertó el atacante, y eso permite reconstruir
     * la clave byte a byte. Sobre HTTP con jitter de red es un ataque poco práctico,
     * pero el costo de hacerlo bien es cero.
     */
    private boolean matches(String provided) {
        return MessageDigest.isEqual(provided.getBytes(StandardCharsets.UTF_8), expectedApiKey);
    }
}
