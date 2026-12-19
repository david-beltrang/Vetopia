package com.vetopia.exception;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.vetopia.dto.ErrorResponse;

import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

/**
 * Manejo de excepciones para los controladores REST (paquete com.vetopia.rest).
 *
 * Este advice es un
 * agregado para que, cuando algo falle, Angular reciba JSON con el código HTTP
 * correcto en lugar de una página de error HTML. Al acotarlo con basePackages,
 * el GlobalExceptionHandler sigue encargándose de los controladores con vistas por se decide seguir con springboot.
 *
 * Gracias a que el error sale como excepción, los controladores REST no llevan
 * try/catch: Spring elige aquí el método según el tipo y arma la respuesta.
 */
@RestControllerAdvice(basePackages = "com.vetopia.rest")
public class RestExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(RestExceptionHandler.class);

    // 404 Not Found: la fila no existe en la BD (dueño, mascota, tratamiento,
    // droga, veterinario o administrador con ese id). Nace en la capa service.
    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ErrorResponse> manejarNoEncontrado(RecursoNoEncontradoException ex,
            HttpServletRequest request) {
        return construir(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    // 404: JPA también puede señalar una entidad ausente (por ejemplo al
    // navegar una relación lazy que ya no existe). Se unifica con nuestro 404.
    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<ErrorResponse> manejarEntidadNoEncontrada(EntityNotFoundException ex,
            HttpServletRequest request) {
        return construir(HttpStatus.NOT_FOUND, "No se encontró el recurso solicitado.", request);
    }

    // 400 Bad Request: la petición llegó con datos que la capa service rechaza
    // (id nulo, campos obligatorios sin enviar, relación sin seleccionar...).
    @ExceptionHandler(ParametroInvalidoException.class)
    public ResponseEntity<ErrorResponse> manejarParametroInvalido(ParametroInvalidoException ex,
            HttpServletRequest request) {
        return construir(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    // 400: errores de Bean Validation (@NotNull, @Positive, @Min...) en el body
    // de un DTO. Se listan los campos inválidos para que Angular pueda resaltarlos.
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> manejarValidacion(MethodArgumentNotValidException ex,
            HttpServletRequest request) {
        String detalle = ex.getBindingResult().getAllErrors().stream()
                .map(DefaultMessageSourceResolvable::getDefaultMessage)
                .filter(mensaje -> mensaje != null && !mensaje.isBlank())
                .collect(Collectors.joining("; "));
        return construir(HttpStatus.BAD_REQUEST,
                detalle.isEmpty() ? "La petición contiene datos inválidos." : detalle, request);
    }

    // 400: validaciones de restricciones en parámetros de método o entidades.
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> manejarViolacionRestriccion(ConstraintViolationException ex,
            HttpServletRequest request) {
        return construir(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    // 409: una regla del negocio impide la operación (por ejemplo dar de alta
    // una mascota que ya está inactiva).
    @ExceptionHandler(ReglaNegocioException.class)
    public ResponseEntity<ErrorResponse> manejarReglaNegocio(ReglaNegocioException ex,
            HttpServletRequest request) {
        return construir(HttpStatus.CONFLICT, ex.getMessage(), request);
    }

    // 422: un reporte supera el máximo de filas permitido.
    @ExceptionHandler(ReporteDemasiadoGrandeException.class)
    public ResponseEntity<ErrorResponse> manejarReporteGrande(ReporteDemasiadoGrandeException ex,
            HttpServletRequest request) {
        return construir(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage(), request);
    }

    // 403 Forbidden: el usuario está autenticado, pero no tiene permiso sobre
    // el recurso (por ejemplo, un cliente consultando la factura de otro dueño).
    @ExceptionHandler(AccesoDenegadoException.class)
    public ResponseEntity<ErrorResponse> manejarAccesoDenegado(AccesoDenegadoException ex,
            HttpServletRequest request) {
        return construir(HttpStatus.FORBIDDEN, ex.getMessage(), request);
    }

    // 401 Unauthorized: el login no coincide con ningún usuario.
    @ExceptionHandler(CredencialesInvalidasException.class)
    public ResponseEntity<ErrorResponse> manejarCredencialesInvalidas(CredencialesInvalidasException ex,
            HttpServletRequest request) {
        return construir(HttpStatus.UNAUTHORIZED, ex.getMessage(), request);
    }

    // 400: un dato excede el tamaño de una columna o viola una restricción de
    // integridad (por ejemplo, una cédula de más de 10 dígitos). Se responde
    // con un mensaje amigable en lugar del detalle SQL.
    @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> manejarIntegridad(org.springframework.dao.DataIntegrityViolationException ex,
            HttpServletRequest request) {
        LOGGER.warn("Violación de integridad al procesar {}: {}", request.getRequestURI(), ex.getMessage());
        return construir(HttpStatus.BAD_REQUEST,
                "Alguno de los datos excede el tamaño permitido o ya existe en el sistema. Verifica la información.",
                request);
    }

    // 500: red de seguridad para lo que no anticipamos. No se devuelve el
    // mensaje original porque podría filtrar detalles internos (SQL, rutas...).
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> manejarErrorGeneral(Exception ex, HttpServletRequest request) {
        // Se registra el detalle en el servidor para poder diagnosticar sin
        // filtrar información interna en la respuesta al cliente.
        LOGGER.error("Error inesperado al procesar {}", request.getRequestURI(), ex);
        return construir(HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un error inesperado. Intente nuevamente.", request);
    }

    // Arma el cuerpo y el código de una sola vez para no repetir el armado en
    // cada método de arriba.
    private ResponseEntity<ErrorResponse> construir(HttpStatus estado, String mensaje, HttpServletRequest request) {
        ErrorResponse cuerpo = new ErrorResponse(
                LocalDateTime.now(),
                estado.value(),
                estado.getReasonPhrase(),
                mensaje,
                request.getRequestURI());
        return ResponseEntity.status(estado).body(cuerpo);
    }
}
