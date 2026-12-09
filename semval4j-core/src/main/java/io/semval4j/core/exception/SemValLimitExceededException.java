package io.semval4j.core.exception;

/**
 * Raised by the synchronous API when a configured local limit (number of rules,
 * size of the state, concurrency) prevents an evaluation. No provider call has
 * been made. This is a resource-protection outcome, not a semantic judgement.
 */
public class SemValLimitExceededException extends SemValException {

    private final String limit;

    /**
     * @param limit   name of the limit that was exceeded (for example {@code "maxRules"})
     * @param message safe message without payload data
     */
    public SemValLimitExceededException(String limit, String message) {
        super(message);
        this.limit = limit;
    }

    /** @return name of the exceeded limit */
    public String limit() {
        return limit;
    }
}
