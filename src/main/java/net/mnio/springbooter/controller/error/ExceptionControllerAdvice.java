package net.mnio.springbooter.controller.error;

import net.mnio.springbooter.controller.error.exceptions.HttpException;
import net.mnio.springbooter.controller.error.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Map;
import java.util.TreeMap;

@ControllerAdvice
public class ExceptionControllerAdvice extends ResponseEntityExceptionHandler {

    @Autowired
    private ErrorHandlerComponent errorHandlerComponent;

    @ExceptionHandler(HttpException.class)
    protected ResponseEntity<Object> handleHttpException(final HttpException ex) {
        return errorHandlerComponent.handleException(ex);
    }

    /**
     * E.g. e-mail is already used or somebody else has changed the same data.
     */
    @ExceptionHandler({DataIntegrityViolationException.class, OptimisticLockingFailureException.class})
    protected ResponseEntity<Object> handleConflict(final Exception ex) {
        return errorHandlerComponent.handleException(ex, HttpStatus.CONFLICT, null);
    }

    @ExceptionHandler(MultipartException.class)
    protected ResponseEntity<Object> handleMultipart(final MultipartException ex) {
        return errorHandlerComponent.handleException(ex, HttpStatus.BAD_REQUEST, null);
    }

    @ExceptionHandler(Throwable.class)
    protected ResponseEntity<Object> handleCatchAll(final Throwable ex) {
        return errorHandlerComponent.handleException(ex, HttpStatus.INTERNAL_SERVER_ERROR, null);
    }

    @Override
    protected ResponseEntity<Object> handleNoResourceFoundException(final NoResourceFoundException ex, final HttpHeaders headers, final HttpStatusCode status, final WebRequest request) {
        final String requestUri = ((ServletWebRequest) request).getRequest().getRequestURI();
        return errorHandlerComponent.handleException(new NotFoundException(requestUri));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(final MethodArgumentNotValidException ex, final HttpHeaders headers, final HttpStatusCode status, final WebRequest request) {
        final Map<String, Object> messageByField = new TreeMap<>();
        for (final FieldError error : ex.getFieldErrors()) {
            messageByField.put(error.getField(), error.getDefaultMessage());
        }
        return errorHandlerComponent.handleException(ex, HttpStatus.BAD_REQUEST, messageByField);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(final Exception ex, final Object body, final HttpHeaders headers, final HttpStatusCode status, final WebRequest request) {
        final ProblemDetail problem = body instanceof ProblemDetail p ? p : ex instanceof ErrorResponse e ? e.getBody() : null;
        final boolean hasDetail = status.is4xxClientError() && problem != null && problem.getDetail() != null;
        final Map<String, Object> data = hasDetail ? Map.of("message", problem.getDetail()) : null;

        final ResponseEntity<Object> response = errorHandlerComponent.handleException(ex, HttpStatus.valueOf(status.value()), data);
        return ResponseEntity.status(status).headers(headers).body(response.getBody());
    }
}
