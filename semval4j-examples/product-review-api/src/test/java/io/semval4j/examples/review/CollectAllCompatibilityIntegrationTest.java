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
 * The 0.1.1 default ({@code collect-all}) is unchanged after upgrading: one validation pass reports
 * structural and semantic violations together, and the provider is called even when structural
 * constraints fail.
 */
@SpringBootTest(properties = {
        "semval4j.enabled=true",
        "semval4j.api-key=unused-in-tests",
        "semval4j.validation.order=collect-all"
})
@AutoConfigureMockMvc
class CollectAllCompatibilityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CountingScenarioProvider provider;

    @BeforeEach
    void reset() {
        provider.reset();
    }

    @Test
    void structuralAndSemanticViolationsAreCollectedTogether() throws Exception {
        mockMvc.perform(post("/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "product": "", "rating": 0, "comment": "" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(4))
                .andExpect(jsonPath("$.errors", org.hamcrest.Matchers.hasItem(
                        org.hamcrest.Matchers.containsString("rating-consistency"))));

        assertThat(provider.calls()).isEqualTo(1);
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
