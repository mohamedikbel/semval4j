package io.semval4j.examples.review;

import io.semval4j.core.model.SemanticAnswer;
import io.semval4j.core.model.SemanticDecisionResult;
import io.semval4j.core.model.SemanticQuestion;
import io.semval4j.core.model.SemanticState;
import io.semval4j.core.provider.SemanticDecisionProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import java.util.List;

/**
 * Local demo provider, active with {@code --spring.profiles.active=demo}.
 *
 * <p>Simulates a Decision Model without any API key or network access: the
 * starter's back-off picks this bean instead of the TypeSafe provider, which
 * demonstrates exactly how a real provider is swapped in.
 */
@Configuration
@Profile("demo")
public class DemoSemanticConfiguration {

    @Bean
    SemanticDecisionProvider demoProvider() {
        return (state, questions) -> {
            List<SemanticAnswer> answers = questions.stream()
                    .map(q -> new SemanticAnswer(q.id(), demoProbability(q.id(), state), null))
                    .toList();
            return new SemanticDecisionResult(answers, "demo", "demo-1");
        };
    }

    /**
     * Deterministic demo "model" shared with the integration tests so the scenarios never drift.
     * It is a keyword stand-in for a Decision Model, not a real one:
     * <ul>
     *   <li>{@code rating-consistency}: 0.97 for ratings {@code >= 4}, else 0.04;</li>
     *   <li>{@code category-match}: 0.50 if the description contains "maybe", 0.95 if it mentions travel
     *   words and the category is TRAVEL, else 0.05;</li>
     *   <li>{@code summary-details-consistency}: 0.03 if the details contain "contradiction", else 0.95;</li>
     *   <li>{@code constructive} / {@code on-topic}: 0.02 for "spam", 0.50 for "maybe", else 0.96;</li>
     *   <li>any other rule: 0.98.</li>
     * </ul>
     */
    public static double demoProbability(String ruleId, SemanticState state) {
        return switch (ruleId) {
            case "rating-consistency" -> {
                Object rating = state.values().get("rating");
                yield rating instanceof Number n && n.intValue() >= 4 ? 0.97 : 0.04;
            }
            case "category-match" -> {
                String description = text(state, "description");
                if (description.contains("maybe")) {
                    yield 0.50;
                }
                boolean travelWords = description.contains("taxi") || description.contains("flight")
                        || description.contains("train");
                yield travelWords && "TRAVEL".equals(state.values().get("category")) ? 0.95 : 0.05;
            }
            case "summary-details-consistency" -> text(state, "details").contains("contradiction") ? 0.03 : 0.95;
            case "constructive", "on-topic" -> {
                String content = text(state, "message") + " " + text(state, "body");
                yield content.contains("spam") ? 0.02 : content.contains("maybe") ? 0.50 : 0.96;
            }
            default -> 0.98;
        };
    }

    private static String text(SemanticState state, String key) {
        Object value = state.values().get(key);
        return value == null ? "" : value.toString().toLowerCase(java.util.Locale.ROOT);
    }
}
