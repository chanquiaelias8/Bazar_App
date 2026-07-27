package com.proyect.Bazar.config;

import com.proyect.Bazar.security.ApiKeyFilter;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.method.HandlerMethod;

import java.util.List;

/**
 * Metadatos generales de la API que se muestran en el encabezado de Swagger UI.
 * Los endpoints se documentan solos: springdoc los descubre escaneando los
 * @RestController y los DTOs (incluidas las anotaciones de Bean Validation,
 * que aparecen como restricciones en el schema).
 */
@Configuration
public class OpenApiConfig {

    /** Nombre interno del esquema; enlaza la definición en components con cada operación. */
    private static final String ESQUEMA_API_KEY = "ApiKeyAuth";

    @Bean
    public OpenAPI bazarOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API de Gestión de Bazar")
                        .version("1.0.0")
                        .description("""
                                API REST para la gestión de productos, clientes y ventas de un bazar.

                                **Códigos de estado usados:**
                                - `200` operación exitosa
                                - `201` recurso creado (incluye header `Location`)
                                - `204` eliminación exitosa, sin contenido
                                - `400` error de validación en el cuerpo o en los parámetros
                                - `404` el recurso solicitado no existe
                                - `409` conflicto con una regla de negocio (DNI duplicado, stock insuficiente,
                                  baja de un recurso referenciado por una venta)
                                - `429` se superó el límite de solicitudes por IP

                                ## Autenticación

                                Las operaciones de **lectura** (`GET`) son públicas.

                                Las de **escritura** (`POST`, `PUT`, `DELETE`) exigen el header
                                `X-API-KEY`. En Swagger UI, cargalo una sola vez con el botón
                                **Authorize** y queda aplicado a todas las operaciones que lo pidan
                                (se distinguen por el ícono de candado).

                                ## Límites de uso

                                Rate limiting por IP. Cada respuesta trae los headers
                                `X-RateLimit-Limit` y `X-RateLimit-Remaining`; ante un `429`, el
                                header `Retry-After` indica los segundos a esperar.
                                """)
                        .contact(new Contact().name("Proyecto Integrador"))
                        .license(new License().name("Uso académico")))
                // Declara el esquema una vez en components. Sin esto, el botón
                // "Authorize" ni siquiera aparece en Swagger UI.
                .components(new Components()
                        .addSecuritySchemes(ESQUEMA_API_KEY, new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name(ApiKeyFilter.API_KEY_HEADER)
                                .description("Clave requerida para POST, PUT y DELETE.")));
    }

    /**
     * Marca como protegidas solo las operaciones de escritura.
     *
     * La alternativa era anotar a mano cada método con @SecurityRequirement en los
     * tres controllers: nueve anotaciones que hay que acordarse de repetir en cada
     * endpoint nuevo, y que se desincronizan del filtro en cuanto alguien se olvide.
     *
     * Este customizer deriva la doc de la MISMA regla que aplica ApiKeyFilter —
     * "¿es un método de escritura?" — así que la documentación no puede quedar
     * mintiendo respecto del comportamiento real.
     */
    @Bean
    public OperationCustomizer marcarEscriturasComoProtegidas() {
        return (operation, handlerMethod) -> {
            if (!esEscritura(handlerMethod)) {
                return operation;
            }
            operation.addSecurityItem(new SecurityRequirement().addList(ESQUEMA_API_KEY));
            operation.getResponses()
                    .addApiResponse("401", new ApiResponse()
                            .description("Falta el header X-API-KEY o es inválido"))
                    .addApiResponse("429", new ApiResponse()
                            .description("Se superó el límite de solicitudes por IP"));
            return operation;
        };
    }

    private boolean esEscritura(HandlerMethod handlerMethod) {
        return List.of(PostMapping.class, PutMapping.class, PatchMapping.class, DeleteMapping.class)
                .stream()
                .anyMatch(anotacion -> handlerMethod.getMethodAnnotation(anotacion) != null);
    }
}
