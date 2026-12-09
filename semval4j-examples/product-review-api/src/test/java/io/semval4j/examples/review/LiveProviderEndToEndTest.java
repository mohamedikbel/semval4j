package io.semval4j.examples.review;

import io.semval4j.core.engine.SemanticEvaluationListener;
import io.semval4j.core.model.SemanticValidationReport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full stack end-to-end: HTTP request → Spring MVC → deterministic-first {@code @Valid} → starter →
 * TypeSafe provider → real Jev model over the network. Opt-in through {@code TYPESAFE_API_KEY}
 * (application.yml reads it); no fake provider is registered here.
 */
@EnabledIfEnvironmentVariable(named = "TYPESAFE_API_KEY", matches = ".+")
@SpringBootTest(properties = "semval4j.request-timeout=30s")
@AutoConfigureMockMvc
class LiveProviderEndToEndTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RecordingListener listener;

    @BeforeEach
    void reset() {
        listener.reports.clear();
    }

    private int send(String path, String json) throws Exception {
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(json))
                .andReturn().getResponse().getStatus();
    }

    @Test
    void consistentReviewIsAcceptedByTheRealModel() throws Exception {
        int status = send("/reviews", """
                {"product":"Samsung Galaxy S26","rating":5,
                 "comment":"Fantastic phone, the screen is gorgeous and the battery lasts two days. I love it."}
                """);
        assertThat(status).isEqualTo(204);
        assertThat(listener.reports).singleElement()
                .satisfies(r -> assertThat(r.provider()).isEqualTo("typesafe"));
    }

    @Test
    void inconsistentReviewIsSemanticallyRejectedByTheRealModel() throws Exception {
        int status = send("/reviews", """
                {"product":"Samsung Galaxy S26","rating":1,
                 "comment":"Excellent phone, fast, great screen, I recommend it to everyone!"}
                """);
        assertThat(status).isEqualTo(422);
    }

    @Test
    void structurallyInvalidReviewNeverReachesTheProvider() throws Exception {
        int status = send("/reviews", """
                {"product":"","rating":9,"comment":""}
                """);
        assertThat(status).isEqualTo(400);
        assertThat(listener.reports).isEmpty();
    }

    @Test
    void expenseClassificationGoesThroughTheProgrammaticApi() throws Exception {
        int consistent = send("/expenses", """
                {"description":"Taxi from Paris CDG airport to the client office","category":"TRAVEL","amount":48.0}
                """);
        int mismatch = send("/expenses", """
                {"description":"Annual IntelliJ IDEA software licence","category":"MEALS","amount":199.0}
                """);
        assertThat(consistent).isIn(200, 202);
        assertThat(mismatch).isIn(422, 202);
        assertThat(listener.reports).hasSize(2).allSatisfy(r -> assertThat(r.isCompleted()).isTrue());
    }

    /** Collects every evaluation report published by the engine. */
    static final class RecordingListener implements SemanticEvaluationListener {
        final List<SemanticValidationReport> reports = new CopyOnWriteArrayList<>();

        @Override
        public void onEvaluation(SemanticValidationReport report) {
            reports.add(report);
        }
    }

    @TestConfiguration
    static class Config {
        @Bean
        RecordingListener recordingListener() {
            return new RecordingListener();
        }
    }
}
