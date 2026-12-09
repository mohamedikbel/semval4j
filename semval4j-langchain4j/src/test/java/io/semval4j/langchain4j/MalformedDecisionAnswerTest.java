package io.semval4j.langchain4j;

import io.semval4j.core.exception.SemValProviderException;
import io.semval4j.core.model.FailureCategory;
import io.semval4j.core.model.SemanticQuestion;
import io.semval4j.core.model.SemanticState;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MalformedDecisionAnswerTest {

    private static final List<SemanticQuestion> QUESTIONS = List.of(new SemanticQuestion("a", "q"));

    @Test
    void outOfRangeOrNanScoresAreInvalidResponses() {
        for (double bad : new double[]{Double.NaN, -0.1, 1.1, Double.POSITIVE_INFINITY}) {
            LangChain4jDecisionProvider provider = new LangChain4jDecisionProvider(
                    request -> new DecisionResponse(List.of(new DecisionAnswer("a", bad))));
            SemValProviderException e = assertThrows(SemValProviderException.class,
                    () -> provider.evaluate(SemanticState.of(Map.of()), QUESTIONS));
            assertEquals(FailureCategory.INVALID_RESPONSE, e.category(), "score " + bad);
        }
    }

    @Test
    void nullAnswersAreInvalidResponses() {
        LangChain4jDecisionProvider provider = new LangChain4jDecisionProvider(
                request -> new DecisionResponse(Arrays.asList(new DecisionAnswer(null, 0.5))));
        assertEquals(FailureCategory.INVALID_RESPONSE, assertThrows(SemValProviderException.class,
                () -> provider.evaluate(SemanticState.of(Map.of()), QUESTIONS)).category());
    }

    @Test
    void nullStateValuesReachTheDecisionModel() {
        Map<String, Object> values = new HashMap<>();
        values.put("comment", null);
        Map<String, Object>[] seen = new Map[1];
        new LangChain4jDecisionProvider(request -> {
            seen[0] = request.state();
            return new DecisionResponse(List.of(new DecisionAnswer("a", 0.5)));
        }, "m", "custom").evaluate(SemanticState.of(values), QUESTIONS);
        assertNull(seen[0].get("comment"));
        assertEquals(true, seen[0].containsKey("comment"));
    }

    @Test
    void providerNameIsReported() {
        assertEquals("custom", new LangChain4jDecisionProvider(
                request -> new DecisionResponse(List.of(new DecisionAnswer("a", 0.5))), "m", "custom")
                .evaluate(SemanticState.of(Map.of()), QUESTIONS).provider());
    }
}
