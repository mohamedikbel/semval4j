package io.semval4j.examples.review;

import io.semval4j.core.model.FailureCategory;
import io.semval4j.test.FakeSemanticDecisionProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Example F - a provider timeout is not a semantic rejection: the API answers 503
 * (retry later), never 400/422, on both the declarative and the programmatic path.
 */
@SpringBootTest(properties = {"semval4j.enabled=true", "semval4j.api-key=unused-in-tests"})
@AutoConfigureMockMvc
class ProviderFailureIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private FakeSemanticDecisionProvider provider;

    @Test
    void timeoutOnTheValidPathIsServiceUnavailable() throws Exception {
        mockMvc.perform(post("/reviews").contentType(MediaType.APPLICATION_JSON).content("""
                        {"product":"Phone","rating":5,"comment":"Excellent"}
                        """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.category").value("TIMEOUT"));
    }

    @Test
    void timeoutOnTheProgrammaticPathIsServiceUnavailable() throws Exception {
        mockMvc.perform(post("/expenses").contentType(MediaType.APPLICATION_JSON).content("""
                        {"description":"Taxi","category":"TRAVEL","amount":10}
                        """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.reason").value("TIMEOUT"));
    }

    @Test
    void structurallyInvalidInputIsStill400EvenWhenTheProviderIsDown() throws Exception {
        mockMvc.perform(post("/reviews").contentType(MediaType.APPLICATION_JSON).content("""
                        {"product":"","rating":9,"comment":""}
                        """))
                .andExpect(status().isBadRequest());
    }

    @TestConfiguration
    static class Config {
        @Bean
        @Primary
        FakeSemanticDecisionProvider timingOutProvider() {
            return FakeSemanticDecisionProvider.builder()
                    .defaultProbability(0.9)
                    .alwaysFail(FailureCategory.TIMEOUT)
                    .build();
        }
    }
}
