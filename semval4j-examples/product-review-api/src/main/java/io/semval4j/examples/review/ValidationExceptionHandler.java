package io.semval4j.examples.review;

import io.semval4j.core.exception.SemValLimitExceededException;
import io.semval4j.core.exception.SemValProviderException;
import jakarta.validation.ValidationException;
import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;
import java.util.Map;

/**
 * HTTP mapping of validation outcomes. This belongs to the application, not to SemVal4j:
 *
 * <ul>
 *   <li>400 - structural (deterministic) violations;</li>
 *   <li>422 - semantic rejection (only semantic violations);</li>
 *   <li>503 - the Decision Model could not be consulted (timeout, outage, rate limit, local capacity):
 *   the input was <em>not</em> judged invalid;</li>
 *   <li>413 - the input exceeds the configured semantic evaluation limits.</li>
 * </ul>
 */
@RestControllerAdvice
public class ValidationExceptionHandler {

    private static final String SEMANTIC_CONSTRAINT = "SemanticValid";

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, Object>> handle(MethodArgumentNotValidException ex) {
        List<ObjectError> errors = ex.getBindingResult().getAllErrors();
        boolean onlySemantic = !errors.isEmpty()
                && errors.stream().allMatch(error -> SEMANTIC_CONSTRAINT.equals(error.getCode()));
        List<String> messages = errors.stream().map(DefaultMessageSourceResolvable::getDefaultMessage).toList();
        HttpStatus status = onlySemantic ? HttpStatus.UNPROCESSABLE_ENTITY : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(Map.of("errors", messages));
    }

    /**
     * Bean Validation wraps exceptions thrown by constraint validators in a {@link ValidationException}:
     * unwrap it to tell an unavailable provider from a genuine bug.
     */
    @ExceptionHandler(ValidationException.class)
    ResponseEntity<Map<String, Object>> handle(ValidationException ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof SemValProviderException provider) {
                ResponseEntity.BodyBuilder builder = ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE);
                provider.retryAfter().ifPresent(delay ->
                        builder.header(HttpHeaders.RETRY_AFTER, Long.toString(Math.max(1, delay.toSeconds()))));
                return builder.body(Map.of("error", "semantic-validation-unavailable",
                        "category", provider.category().name()));
            }
            if (cause instanceof SemValLimitExceededException limit) {
                HttpStatus status = "maxConcurrentEvaluations".equals(limit.limit())
                        ? HttpStatus.SERVICE_UNAVAILABLE
                        : HttpStatus.PAYLOAD_TOO_LARGE;
                return ResponseEntity.status(status).body(Map.of("error", "semantic-validation-limit",
                        "limit", limit.limit()));
            }
        }
        throw ex;
    }
}
