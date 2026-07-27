package com.proyect.Bazar.security;

import com.proyect.Bazar.exception.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Serializa un {@link ApiError} directamente sobre la respuesta.
 *
 * Los filtros corren ANTES del DispatcherServlet, así que una excepción lanzada
 * ahí nunca llega al @RestControllerAdvice: Spring MVC todavía no entró en juego.
 * Si no escribiéramos el cuerpo a mano, el cliente recibiría la página de error
 * por defecto del contenedor (HTML) y el formato de error de la API dejaría de
 * ser uniforme. Por eso reusamos el mismo record ApiError.
 *
 * El ObjectMapper se inyecta (no se instancia con `new`) para heredar la
 * configuración que Boot ya aplicó, sobre todo el manejo de java.time: así el
 * `timestamp` del ApiError sale en ISO-8601 y no como timestamp numérico, igual
 * que en los errores que devuelve el @RestControllerAdvice.
 *
 * Ojo con el import: Spring Boot 4 usa Jackson 3, cuyo ObjectMapper está en
 * `tools.jackson.databind`. El viejo `com.fasterxml.jackson.databind.ObjectMapper`
 * también está en el classpath (lo arrastra springdoc), pero NO hay un bean de ese
 * tipo y la inyección falla al arrancar.
 */
@Component
public class JsonErrorWriter {

    private final ObjectMapper objectMapper;

    public JsonErrorWriter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void write(HttpServletRequest request, HttpServletResponse response,
                      HttpStatus status, String mensaje) throws IOException {
        ApiError body = ApiError.of(
                status.value(),
                status.getReasonPhrase(),
                mensaje,
                request.getRequestURI());

        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getOutputStream(), body);
    }
}
