package io.semval4j.examples.review;

import io.semval4j.core.model.SemanticAnswer;
import io.semval4j.core.model.SemanticDecisionResult;
import io.semval4j.core.model.SemanticQuestion;
import io.semval4j.core.model.SemanticState;
import io.semval4j.core.provider.SemanticDecisionProvider;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Offline provider for the example tests: answers with {@link DemoSemanticConfiguration#demoProbability},
 * counts calls and records every state it receives (to prove what leaves the application).
 */
final class CountingScenarioProvider implements SemanticDecisionProvider {

    private final AtomicInteger calls = new AtomicInteger();
    private final List<SemanticState> states = new CopyOnWriteArrayList<>();

    @Override
    public SemanticDecisionResult evaluate(SemanticState state, List<SemanticQuestion> questions) {
        calls.incrementAndGet();
        states.add(state);
        return new SemanticDecisionResult(questions.stream()
                .map(q -> new SemanticAnswer(q.id(), DemoSemanticConfiguration.demoProbability(q.id(), state), null))
                .toList(), "test", "test-1");
    }

    int calls() {
        return calls.get();
    }

    List<SemanticState> states() {
        return List.copyOf(states);
    }

    void reset() {
        calls.set(0);
        states.clear();
    }
}
