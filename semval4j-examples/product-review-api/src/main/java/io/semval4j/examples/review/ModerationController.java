package io.semval4j.examples.review;

import io.semval4j.jakarta.SemanticValidationScope;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Example D endpoints. The request thread only runs the structural constraints
 * ({@link SemanticValidationScope#structuralOnly}), so it never waits for a provider whatever the
 * {@code semval4j.validation.order} setting; the semantic rule is evaluated by {@link ModerationService}.
 */
@RestController
public class ModerationController {

    private final ModerationService moderation;
    private final Validator validator;

    public ModerationController(ModerationService moderation, Validator validator) {
        this.moderation = moderation;
        this.validator = validator;
    }

    @PostMapping("/posts")
    public ResponseEntity<Map<String, Object>> submit(@RequestHeader("Idempotency-Key") String idempotencyKey,
                                                      @RequestBody ForumPost post) {
        Set<ConstraintViolation<ForumPost>> violations =
                SemanticValidationScope.structuralOnly(() -> validator.validate(post));
        if (!violations.isEmpty()) {
            List<String> errors = violations.stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage()).sorted().toList();
            return ResponseEntity.badRequest().body(Map.of("errors", errors));
        }
        ModerationService.Submission submission = moderation.submit(idempotencyKey, post);
        return ResponseEntity.accepted()
                .location(URI.create("/posts/" + submission.id()))
                .body(Map.of("id", submission.id(), "status", submission.status().name()));
    }

    @GetMapping("/posts/{id}")
    public ResponseEntity<Map<String, String>> status(@PathVariable("id") String id) {
        return moderation.find(id)
                .map(s -> ResponseEntity.ok(Map.of("id", s.id(), "status", s.status().name())))
                .orElse(ResponseEntity.notFound().build());
    }
}
