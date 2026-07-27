package com.proyect.Bazar.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * @RestControllerAdvice = @ControllerAdvice + @ResponseBody.
 * Centraliza el mapeo excepción -> status HTTP para todos los controllers.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** 404 - el recurso pedido no existe. */
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex,
                                                   HttpServletRequest request) {
        ApiError body = ApiError.of(
                HttpStatus.NOT_FOUND.value(),
                HttpStatus.NOT_FOUND.getReasonPhrase(),
                ex.getMessage(),
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    /** 400 - falló @Valid sobre un @RequestBody. Devuelve el detalle campo por campo. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidacion(MethodArgumentNotValidException ex,
                                                     HttpServletRequest request) {
        Map<String, String> errores = new LinkedHashMap<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            errores.merge(fe.getField(), fe.getDefaultMessage(), (a, b) -> a + "; " + b);
        }
        ApiError body = ApiError.deValidacion(
                HttpStatus.BAD_REQUEST.value(),
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                "Error de validación en los datos enviados",
                request.getRequestURI(),
                errores);
        return ResponseEntity.badRequest().body(body);
    }

    /** 400 - la URL trae un tipo incompatible, p. ej. /productos/abc con {codigo} Long. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTipoInvalido(MethodArgumentTypeMismatchException ex,
                                                       HttpServletRequest request) {
        String mensaje = "El parámetro '%s' tiene un valor inválido: '%s'"
                .formatted(ex.getName(), ex.getValue());
        ApiError body = ApiError.of(
                HttpStatus.BAD_REQUEST.value(),
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                mensaje,
                request.getRequestURI());
        return ResponseEntity.badRequest().body(body);
    }

    /** 409 - regla de negocio violada (ej: stock insuficiente al cargar una venta). */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiError> handleNegocio(BusinessException ex,
                                                  HttpServletRequest request) {
        ApiError body = ApiError.of(
                HttpStatus.CONFLICT.value(),
                HttpStatus.CONFLICT.getReasonPhrase(),
                ex.getMessage(),
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    /**
     * 409 - una constraint de la base rechazó la operación (ej: DNI duplicado
     * que se coló por una condición de carrera, o borrado de un registro
     * referenciado por otra tabla). Sin este handler caería en el 500 genérico.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleIntegridad(DataIntegrityViolationException ex,
                                                     HttpServletRequest request) {
        ApiError body = ApiError.of(
                HttpStatus.CONFLICT.value(),
                HttpStatus.CONFLICT.getReasonPhrase(),
                "La operación viola una restricción de integridad de los datos",
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    /**
     * 404 - la URL no corresponde a ningún endpoint. Sin este handler caía en el
     * 500 genérico, que además es peor que un error de cosmética: le dice a quien
     * escanea la API que ahí pasó "algo", en vez del aburrido "no existe".
     *
     * Van las dos excepciones porque Spring lanza una u otra según la config:
     * NoResourceFoundException viene del handler de recursos estáticos, y con
     * spring.web.resources.add-mappings=false (que sí queremos) ese handler no
     * existe y el DispatcherServlet tira NoHandlerFoundException.
     */
    @ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
    public ResponseEntity<ApiError> handleRutaInexistente(Exception ex,
                                                          HttpServletRequest request) {
        ApiError body = ApiError.of(
                HttpStatus.NOT_FOUND.value(),
                HttpStatus.NOT_FOUND.getReasonPhrase(),
                "El endpoint solicitado no existe",
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }

    /** 405 - la ruta existe pero no acepta ese verbo (ej: PATCH sobre /productos/{id}). */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiError> handleMetodoNoSoportado(HttpRequestMethodNotSupportedException ex,
                                                            HttpServletRequest request) {
        ApiError body = ApiError.of(
                HttpStatus.METHOD_NOT_ALLOWED.value(),
                HttpStatus.METHOD_NOT_ALLOWED.getReasonPhrase(),
                "El método %s no está permitido en este endpoint".formatted(ex.getMethod()),
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(body);
    }

    /**
     * 400 - el body no es JSON válido o no se puede mapear al DTO.
     *
     * Importante NO reenviar ex.getMessage(): trae el detalle del parser de Jackson
     * con nombres de clases internas y hasta un fragmento del payload. Mensaje genérico.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleBodyIlegible(HttpMessageNotReadableException ex,
                                                       HttpServletRequest request) {
        ApiError body = ApiError.of(
                HttpStatus.BAD_REQUEST.value(),
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                "El cuerpo de la solicitud está ausente o no es un JSON válido",
                request.getRequestURI());
        return ResponseEntity.badRequest().body(body);
    }

    /** 415 - Content-Type distinto de application/json. */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiError> handleMediaType(HttpMediaTypeNotSupportedException ex,
                                                    HttpServletRequest request) {
        ApiError body = ApiError.of(
                HttpStatus.UNSUPPORTED_MEDIA_TYPE.value(),
                HttpStatus.UNSUPPORTED_MEDIA_TYPE.getReasonPhrase(),
                "El Content-Type debe ser application/json",
                request.getRequestURI());
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(body);
    }

    /**
     * 500 - red de contención para lo verdaderamente inesperado.
     *
     * Dos reglas que van juntas:
     *  - Al cliente le va un mensaje fijo. El getMessage() de una excepción de
     *    Hibernate o del driver JDBC suele contener la consulta, el nombre de la
     *    tabla o de la constraint: es reconocimiento gratis para un atacante.
     *  - Pero el detalle SÍ se loguea del lado del servidor. Sin este log el 500
     *    queda mudo y no hay forma de diagnosticar nada en producción.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleGenerico(Exception ex,
                                                   HttpServletRequest request) {
        log.error("Error no controlado en {} {}", request.getMethod(), request.getRequestURI(), ex);

        ApiError body = ApiError.of(
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase(),
                "Ocurrió un error inesperado",
                request.getRequestURI());
        return ResponseEntity.internalServerError().body(body);
    }
}
