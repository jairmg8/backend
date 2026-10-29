package pe.edu.utp.simap.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import pe.edu.utp.simap.logging.EventosSeguridad;
import pe.edu.utp.simap.logging.RegistroPeticionesFilter;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** requestId: codigo que el usuario puede reportar para ubicar el error en los logs. */
    public record ErrorDto(OffsetDateTime fecha, int status, String error, String mensaje, Map<String, String> campos,
                           String requestId) {}

    private ResponseEntity<ErrorDto> respuesta(HttpStatus status, String mensaje, Map<String, String> campos) {
        return ResponseEntity.status(status)
                .body(new ErrorDto(OffsetDateTime.now(), status.value(), status.getReasonPhrase(), mensaje, campos,
                        MDC.get(RegistroPeticionesFilter.MDC_REQUEST_ID)));
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorDto> api(ApiException ex, HttpServletRequest request) {
        // 403 de negocio (p. ej. transicion de estado no permitida). Los del login ya los registra AuthService.
        if (ex.getStatus() == HttpStatus.FORBIDDEN && !"/api/auth/login".equals(request.getRequestURI())) {
            EventosSeguridad.accesoDenegado(403, request.getMethod(), request.getRequestURI(), ex.getMessage());
        }
        return respuesta(ex.getStatus(), ex.getMessage(), null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDto> validacion(MethodArgumentNotValidException ex) {
        Map<String, String> campos = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(fe -> campos.putIfAbsent(fe.getField(), fe.getDefaultMessage()));
        return respuesta(HttpStatus.BAD_REQUEST, "Datos invalidos", campos);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorDto> restricciones(ConstraintViolationException ex) {
        Map<String, String> campos = ex.getConstraintViolations().stream()
                .collect(Collectors.toMap(v -> v.getPropertyPath().toString(), v -> v.getMessage(), (a, b) -> a, LinkedHashMap::new));
        return respuesta(HttpStatus.BAD_REQUEST, "Datos invalidos", campos);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestPartException.class})
    public ResponseEntity<ErrorDto> malFormado(Exception ex) {
        return respuesta(HttpStatus.BAD_REQUEST, "Solicitud mal formada", null);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorDto> noEncontrado(NoResourceFoundException ex) {
        return respuesta(HttpStatus.NOT_FOUND, "Recurso no encontrado", null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorDto> metodo(HttpRequestMethodNotSupportedException ex) {
        return respuesta(HttpStatus.METHOD_NOT_ALLOWED, "Metodo no permitido", null);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorDto> archivoGrande(MaxUploadSizeExceededException ex) {
        return respuesta(HttpStatus.PAYLOAD_TOO_LARGE, "Los archivos superan el tamano permitido", null);
    }

    @ExceptionHandler({AccessDeniedException.class, AuthorizationDeniedException.class})
    public ResponseEntity<ErrorDto> denegado(Exception ex, HttpServletRequest request) {
        EventosSeguridad.accesoDenegado(403, request.getMethod(), request.getRequestURI(), "rol sin permiso (@PreAuthorize)");
        return respuesta(HttpStatus.FORBIDDEN, "No tiene permisos para esta operacion", null);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorDto> noAutenticado(AuthenticationException ex) {
        return respuesta(HttpStatus.UNAUTHORIZED, "Credenciales invalidas", null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorDto> integridad(DataIntegrityViolationException ex) {
        log.warn("Violacion de integridad: {}", ex.getMostSpecificCause().getMessage());
        return respuesta(HttpStatus.CONFLICT, "La operacion viola una restriccion de la base de datos", null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorDto> general(Exception ex, HttpServletRequest request) {
        log.error("Error no controlado en {} {}", request.getMethod(), request.getRequestURI(), ex);
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR, "Ocurrio un error inesperado", null);
    }
}
