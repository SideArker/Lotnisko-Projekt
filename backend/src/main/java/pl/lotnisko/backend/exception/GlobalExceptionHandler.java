package pl.lotnisko.backend.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpHeaders headers,
            HttpStatusCode status, WebRequest request
    ) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError error : exception.getBindingResult().getFieldErrors()) {
            errors.putIfAbsent(error.getField(), error.getDefaultMessage());
        }

        ErrorResponse response = errorResponse(status, "Validation failed");
        response.setErrors(errors);
        return handleExceptionInternal(exception, response, headers, status, request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> handleDataIntegrityViolation(
            DataIntegrityViolationException exception, WebRequest request
    ) {
        if (exception instanceof DuplicateKeyException) {
            HttpStatus status = HttpStatus.CONFLICT;
            ErrorResponse response = errorResponse(status, "A record with the same unique values already exists");
            return handleExceptionInternal(exception, response, HttpHeaders.EMPTY, status, request);
        }

        HttpStatus status = HttpStatus.BAD_REQUEST;
        ErrorResponse response = errorResponse(status, "The request violates a data integrity constraint");
        return handleExceptionInternal(exception, response, HttpHeaders.EMPTY, status, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpectedException(Exception exception, WebRequest request) {
        log.error("Unhandled API error", exception);
        return handleExceptionInternal(exception, null, HttpHeaders.EMPTY, HttpStatus.INTERNAL_SERVER_ERROR, request);
    }

    @Override
    protected ResponseEntity<Object> createResponseEntity(
            Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request
    ) {
        if (!(body instanceof ErrorResponse)) {
            HttpStatus knownStatus = HttpStatus.resolve(status.value());
            String message = knownStatus == null ? "HTTP " + status.value() : knownStatus.getReasonPhrase();
            if (status.is4xxClientError() && body instanceof ProblemDetail problem && StringUtils.hasText(problem.getDetail())) {
                message = problem.getDetail();
            }
            body = errorResponse(status, message);
        }

        return ResponseEntity.status(status).headers(headers).contentType(MediaType.APPLICATION_JSON).body(body);
    }

    private static ErrorResponse errorResponse(HttpStatusCode status, String message) {
        ErrorResponse response = new ErrorResponse();
        response.setStatus(status.value());
        response.setMessage(message);
        return response;
    }
}
