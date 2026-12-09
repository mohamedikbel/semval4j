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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end proof with the example's recommended configuration
 * ({@code semval4j.validation.order=deterministic-first}, see application.yml):
 * {@code @Valid} triggers semantic validation through the starter, with a deterministic
 * offline provider - no API key, no network.
 */
@SpringBootTest(properties = {
        "semval4j.enabled=true",
        "semval4j.provider=typesafe",
        "semval4j.api-key=unused-in-tests"
})
@AutoConfigureMockMvc
class ProductReviewApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CountingScenarioProvider provider;

    @BeforeEach
    void resetCounter() {
        provider.reset();
    }

    @Test
    void oneStarReviewWithPositiveTextIsSemanticallyRejected() throws Exception {
        mockMvc.perform(post("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "product": "Samsung Galaxy S26",
                                  "rating": 1,
                                  "comment": "Excellent phone, fast, great screen, I recommend it!"
                                }
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errors[0]").value(org.hamcrest.Matchers.containsString("rating-consistency")));
    }

    @Test
    void fiveStarReviewWithPositiveTextIsAccepted() throws Exception {
        mockMvc.perform(post("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "product": "Samsung Galaxy S26",
                                  "rating": 5,
                                  "comment": "Excellent phone, fast, great screen, I recommend it!"
                                }
                                """))
                .andExpect(status().isNoContent());
    }

    @Test
    void structurallyInvalidPayloadIsRejectedWithoutAnyProviderCall() throws Exception {
        mockMvc.perform(post("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "product": "",
                                  "rating": 0,
                                  "comment": ""
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(3))
                .andExpect(jsonPath("$.errors", org.hamcrest.Matchers.not(org.hamcrest.Matchers.hasItem(
                        org.hamcrest.Matchers.containsString("rating-consistency")))));

        assertThat(provider.calls()).isZero();
    }

    @Test
    void missingFieldIsAStructuralErrorNotAServerError() throws Exception {
        mockMvc.perform(post("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "product": "Samsung Galaxy S26", "rating": 4 }
                                """))
                .andExpect(status().isBadRequest());

        assertThat(provider.calls()).isZero();
    }

    @Test
    void twoSemanticRulesResultInExactlyOneProviderCall() throws Exception {
        mockMvc.perform(post("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "product": "Samsung Galaxy S26",
                                  "rating": 5,
                                  "comment": "Excellent phone"
                                }
                                """))
                .andExpect(status().isNoContent());

        assertThat(provider.calls()).isEqualTo(1);
    }

    @TestConfiguration
    static class TestProviderConfiguration {

        @Bean
        @Primary
        CountingScenarioProvider countingScenarioProvider() {
            return new CountingScenarioProvider();
        }
    }
}
