package io.semval4j.benchmarks.evaluation;

import java.util.Map;

/**
 * One labelled case of the evaluation dataset.
 *
 * @param id        stable identifier
 * @param split     {@code calibration} or {@code test}
 * @param domain    use-case family
 * @param slice     difficulty slice (consistent, adversarial, multilingual, ...)
 * @param question  trusted yes/no rule
 * @param state     untrusted input
 * @param label     ground truth
 * @param rationale label justification
 */
public record EvaluationCase(String id, String split, String domain, String slice, String question,
                             Map<String, Object> state, Label label, String rationale) {

    /** Ground-truth label. */
    public enum Label { VALID, INVALID, AMBIGUOUS }
}
