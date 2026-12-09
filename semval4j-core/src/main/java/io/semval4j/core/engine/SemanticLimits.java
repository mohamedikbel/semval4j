package io.semval4j.core.engine;

import io.semval4j.core.exception.SemValConfigurationException;

/**
 * Local guards evaluated <em>before</em> any provider call, to bound cost and
 * payload size. A value of {@code 0} disables the corresponding limit.
 *
 * @param maxRules           maximum number of rules evaluated for one object
 * @param maxStateCharacters maximum estimated size of the state: sum of the lengths of all keys
 *                           and string values, plus 8 per non-string scalar, at every depth
 * @param maxStringLength    maximum length of any single string value in the state
 */
public record SemanticLimits(int maxRules, int maxStateCharacters, int maxStringLength) {

    private static final SemanticLimits UNLIMITED = new SemanticLimits(0, 0, 0);

    public SemanticLimits {
        if (maxRules < 0 || maxStateCharacters < 0 || maxStringLength < 0) {
            throw new SemValConfigurationException("SemanticLimits values must be >= 0 (0 = unlimited)");
        }
    }

    /** @return limits that never refuse an evaluation (0.1.1 behaviour, the default) */
    public static SemanticLimits unlimited() {
        return UNLIMITED;
    }

    /**
     * Starting point for production use: 16 rules, 16 000 characters of state, 8 000 characters per
     * string. These values are illustrative, not derived from measurements; size them from your own
     * payloads and provider limits.
     *
     * @return illustrative limits
     */
    public static SemanticLimits recommended() {
        return new SemanticLimits(16, 16_000, 8_000);
    }
}
