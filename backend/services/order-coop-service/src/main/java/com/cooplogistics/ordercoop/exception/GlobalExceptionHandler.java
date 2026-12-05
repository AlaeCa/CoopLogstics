package com.cooplogistics.ordercoop.exception;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import java.util.UUID;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private ProblemDetail problem(HttpStatus status, String detail) {
        ProblemDetail result = ProblemDetail.forStatusAndDetail(status, detail);
        result.setTitle(status.getReasonPhrase());
        return result;
    }
    @ExceptionHandler(ApiException.class)
    ProblemDetail business(ApiException error) { return problem(error.status(), error.getMessage()); }
    @ExceptionHandler({MethodArgumentNotValidException.class, ConstraintViolationException.class,
            HandlerMethodValidationException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class, HttpMessageNotReadableException.class})
    ProblemDetail invalid(Exception error) {
        ProblemDetail result = problem(HttpStatus.BAD_REQUEST, "Requete invalide : verifier les champs et leurs contraintes.");
        if (error instanceof MethodArgumentNotValidException validation) {
            result.setProperty("fields", validation.getBindingResult().getFieldErrors().stream()
                    .map(field -> field.getField()).distinct().sorted().toList());
        }
        return result;
    }
    @ExceptionHandler({DataIntegrityViolationException.class, PessimisticLockingFailureException.class})
    ProblemDetail conflict(Exception error) {
        return problem(HttpStatus.CONFLICT, "Conflit de donnees ou operation concurrente. Verifier les identifiants et reessayer.");
    }
    @ExceptionHandler(NoResourceFoundException.class)
    ProblemDetail missing(Exception error) { return problem(HttpStatus.NOT_FOUND, "Ressource introuvable"); }
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ProblemDetail method(Exception error) { return problem(HttpStatus.METHOD_NOT_ALLOWED, "Methode non autorisee"); }
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ProblemDetail media(Exception error) { return problem(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Type de contenu non supporte"); }
    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    ProblemDetail oversized(Exception error) { return problem(HttpStatus.PAYLOAD_TOO_LARGE, "Fichier trop volumineux"); }
    @ExceptionHandler({org.springframework.web.multipart.MultipartException.class,
            org.springframework.web.multipart.support.MissingServletRequestPartException.class})
    ProblemDetail multipart(Exception error) { return problem(HttpStatus.BAD_REQUEST, "Fichier multipart absent ou invalide"); }
    @ExceptionHandler(Exception.class)
    ProblemDetail unexpected(Exception error) {
        String incident = UUID.randomUUID().toString();
        // No request body, credentials or exception message is logged.
        LOG.error("Incident {} ({})", incident, error.getClass().getSimpleName());
        ProblemDetail result = problem(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne. Contacter le support avec cet identifiant.");
        result.setProperty("incidentId", incident);
        return result;
    }
}
