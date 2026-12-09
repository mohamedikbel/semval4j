package io.semval4j.examples.review;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Examples B (expenses), C (contradictions), D (async moderation) and G (privacy). */
@SpringBootTest(properties = {"semval4j.enabled=true", "semval4j.api-key=unused-in-tests"})
@AutoConfigureMockMvc
class ExampleScenariosIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CountingScenarioProvider provider;

    @Autowired
    private ModerationService moderation;

    @BeforeEach
    void reset() {
        provider.reset();
    }

    private void postJson(String path, String body, int expectedStatus) throws Exception {
        mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(expectedStatus));
    }

    // ---- Example B: expense classification -------------------------------------------------

    @Test
    void consistentExpenseIsNeverAFinalApproval() throws Exception {
        mockMvc.perform(post("/expenses").contentType(MediaType.APPLICATION_JSON).content("""
                        {"description":"Taxi from the airport","category":"TRAVEL","amount":42.50,
                         "employeeIban":"FR7630006000011234567890189"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approval").value("pending-human-approval"));

        assertThat(provider.states()).singleElement().satisfies(state -> {
            assertThat(state.values()).containsOnlyKeys("description", "category");
            assertThat(state.values().toString()).doesNotContain("FR76").doesNotContain("42.5");
        });
    }

    @Test
    void mismatchedExpenseIsRejectedAndUncertainOneGoesToReview() throws Exception {
        postJson("/expenses", """
                {"description":"Annual IDE licence","category":"TRAVEL","amount":199}
                """, 422);
        postJson("/expenses", """
                {"description":"maybe a train ticket","category":"TRAVEL","amount":30}
                """, 202);
        assertThat(provider.calls()).isEqualTo(2);
    }

    @Test
    void structurallyInvalidExpenseCostsNothing() throws Exception {
        postJson("/expenses", """
                {"description":"","category":null,"amount":-5}
                """, 400);
        assertThat(provider.calls()).isZero();
    }

    // ---- Example C: contradictions ------------------------------------------------------------

    @Test
    void contradictoryTicketIsSemanticallyRejected() throws Exception {
        postJson("/tickets", """
                {"summary":"Cannot log in","details":"Login works fine; this is a contradiction"}
                """, 422);
        postJson("/tickets", """
                {"summary":"Cannot log in","details":"The login page returns an error after the password step"}
                """, 204);
    }

    // ---- Example G: privacy-first -------------------------------------------------------------

    @Test
    void contactDataNeverLeavesTheApplication() throws Exception {
        postJson("/feedback", """
                {"message":"Delivery was quick, thanks","email":"ada@example.com","phone":"+33 6 12 34 56 78"}
                """, 204);

        assertThat(provider.states()).singleElement().satisfies(state -> {
            assertThat(state.values()).isEqualTo(Map.of("message", "Delivery was quick, thanks"));
            assertThat(state.values().toString()).doesNotContain("ada@").doesNotContain("+33");
        });
    }

    // ---- Example D: asynchronous moderation ---------------------------------------------------

    @Test
    void asyncModerationPublishesRejectsOrRoutesToHumanReview() throws Exception {
        accept("k-1", "Great thread about JVM tuning");
        accept("k-2", "buy cheap spam pills");
        accept("k-3", "maybe relevant, maybe not");

        awaitStatus("k-1", ModerationService.Status.PUBLISHED);
        awaitStatus("k-2", ModerationService.Status.REJECTED);
        awaitStatus("k-3", ModerationService.Status.HUMAN_REVIEW);
        mockMvc.perform(get("/posts/k-3")).andExpect(jsonPath("$.status").value("HUMAN_REVIEW"));
    }

    @Test
    void duplicateSubmissionsAndDeliveriesAreIdempotent() throws Exception {
        accept("dup-1", "Interesting benchmark results");
        accept("dup-1", "Interesting benchmark results");
        awaitStatus("dup-1", ModerationService.Status.PUBLISHED);
        moderation.deliver("dup-1");
        moderation.deliver("dup-1");

        assertThat(provider.calls()).isEqualTo(1);
    }

    @Test
    void structurallyInvalidPostIsRejectedSynchronouslyWithoutProviderCall() throws Exception {
        mockMvc.perform(post("/posts").header("Idempotency-Key", "bad-1")
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"title":"","body":""}
                                """))
                .andExpect(status().isBadRequest());
        assertThat(provider.calls()).isZero();
        assertThat(moderation.find("bad-1")).isEmpty();
    }

    private void accept(String key, String body) throws Exception {
        mockMvc.perform(post("/posts").header("Idempotency-Key", key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"t\",\"body\":\"" + body + "\"}"))
                .andExpect(status().isAccepted());
    }

    private void awaitStatus(String id, ModerationService.Status expected) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 5_000;
        while (System.currentTimeMillis() < deadline) {
            if (moderation.find(id).map(ModerationService.Submission::status).orElse(null) == expected) {
                return;
            }
            Thread.sleep(20);
        }
        assertThat(moderation.find(id).map(ModerationService.Submission::status)).contains(expected);
    }

    @TestConfiguration
    static class Config {
        @Bean
        @Primary
        CountingScenarioProvider countingScenarioProvider() {
            return new CountingScenarioProvider();
        }
    }
}
