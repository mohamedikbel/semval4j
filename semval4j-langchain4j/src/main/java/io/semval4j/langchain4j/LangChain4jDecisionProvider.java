package io.semval4j.langchain4j;

import io.semval4j.core.exception.SemValProviderException;
import io.semval4j.core.model.FailureCategory;
import io.semval4j.core.model.SemanticAnswer;
import io.semval4j.core.model.SemanticDecisionResult;
import io.semval4j.core.model.SemanticQuestion;
import io.semval4j.core.model.SemanticState;
import io.semval4j.core.provider.ProviderExceptions;
import io.semval4j.core.provider.SemanticDecisionProvider;

import java.util.List;
import java.util.Objects;

/**
 * {@link SemanticDecisionProvider} backed by a LangChain4j-style
 * {@link DecisionModel}.
 *
 * <p>Every call builds exactly one {@link DecisionRequest} containing the state
 * and all questions, calls {@code decisionModel.decide(...)} once, extracts the
 * YES probability per question and returns SemVal4j-owned records only.
 *
 * <p>Note: despite the module name, this adapter does not depend on the LangChain4j library;
 * {@link DecisionModel} is a small local port shaped like a decision-model API, which concrete
 * bindings (such as {@code semval4j-typesafe}) implement.
 */
public final class LangChain4jDecisionProvider implements SemanticDecisionProvider {

    /** Provider name reported when none is given. */
    public static final String DEFAULT_PROVIDER_NAME = "langchain4j";

    private final DecisionModel decisionModel;
    private final String model;
    private final String providerName;

    /**
     * Creates a provider using the model's own default decision model.
     */
    public LangChain4jDecisionProvider(DecisionModel decisionModel) {
        this(decisionModel, null);
    }

    /**
     * Creates a provider pinned to a specific decision model identifier.
     */
    public LangChain4jDecisionProvider(DecisionModel decisionModel, String model) {
        this(decisionModel, model, DEFAULT_PROVIDER_NAME);
    }

    /**
     * Creates a provider pinned to a model and reporting the given provider name in results
     * (for example {@code "typesafe"}), so reports and metrics name the real backend.
     */
    public LangChain4jDecisionProvider(DecisionModel decisionModel, String model, String providerName) {
        this.decisionModel = Objects.requireNonNull(decisionModel, "decisionModel must not be null");
        this.model = model;
        this.providerName = providerName == null || providerName.isBlank() ? DEFAULT_PROVIDER_NAME : providerName;
    }

    @Override
    public SemanticDecisionResult evaluate(SemanticState state, List<SemanticQuestion> questions) {
        DecisionRequest request = new DecisionRequest(
                model,
                state.values(),
                questions.stream()
                        .map(q -> new DecisionQuestion(q.id(), q.question()))
                        .toList());

        DecisionResponse response = ProviderExceptions.wrap(() -> decisionModel.decide(request));
        if (response == null) {
            throw new SemValProviderException("Decision model returned null response", FailureCategory.INVALID_RESPONSE);
        }

        List<SemanticAnswer> answers;
        try {
            answers = response.answers().stream()
                    .map(a -> new SemanticAnswer(a.id(), a.yesProbability(), null))
                    .toList();
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new SemValProviderException("Decision model returned a malformed answer",
                    FailureCategory.INVALID_RESPONSE, e);
        }
        return new SemanticDecisionResult(
                answers,
                providerName,
                model);
    }
}
