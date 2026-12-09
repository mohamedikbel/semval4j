package io.semval4j.examples.review;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/** Declarative examples C and G: plain {@code @Valid}, outcomes mapped by {@link ValidationExceptionHandler}. */
@RestController
public class TicketController {

    @PostMapping("/tickets")
    public ResponseEntity<Void> createTicket(@Valid @RequestBody SupportTicket ticket) {
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/feedback")
    public ResponseEntity<Void> sendFeedback(@Valid @RequestBody CustomerFeedback feedback) {
        return ResponseEntity.noContent().build();
    }
}
