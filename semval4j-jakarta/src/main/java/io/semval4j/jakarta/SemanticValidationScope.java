package io.semval4j.jakarta;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Thread-bound switch that lets Jakarta validation run <em>without</em> semantic evaluation.
 *
 * <p>Inside {@link #structuralOnly(Supplier)}, every {@code @SemanticValid} constraint reports
 * "valid" immediately: no state is mapped and no provider is called. Ordinary Jakarta constraints
 * run normally. This is the building block of {@link DeterministicFirstValidator}; applications can
 * also use it directly, for example to validate entities on persistence without remote calls.
 *
 * <p>Jakarta Bean Validation is synchronous, so validation and its constraint validators run on the
 * calling thread; the switch does not propagate to other threads.
 */
public final class SemanticValidationScope {

    private static final ThreadLocal<Pass> CURRENT = new ThreadLocal<>();

    private SemanticValidationScope() {
    }

    /**
     * Result of a structural-only pass.
     *
     * @param value                     what the action returned
     * @param skippedSemanticConstraints how many {@code @SemanticValid} constraints were met and skipped
     * @param <T>                       result type
     */
    public record StructuralPass<T>(T value, int skippedSemanticConstraints) {
    }

    /**
     * Runs the action with semantic evaluation disabled on the current thread.
     *
     * @param action typically a call to {@code Validator.validate(...)}
     * @return what the action returned
     */
    public static <T> T structuralOnly(Supplier<T> action) {
        return runStructuralPass(action).value();
    }

    /**
     * Same as {@link #structuralOnly(Supplier)} and also reports whether semantic constraints were
     * encountered, so callers can skip a second pass when there is nothing semantic to evaluate.
     */
    public static <T> StructuralPass<T> runStructuralPass(Supplier<T> action) {
        Objects.requireNonNull(action, "action must not be null");
        Pass previous = CURRENT.get();
        Pass pass = new Pass();
        CURRENT.set(pass);
        try {
            T value = action.get();
            return new StructuralPass<>(value, pass.skipped);
        } finally {
            if (previous == null) {
                CURRENT.remove();
            } else {
                previous.skipped += pass.skipped;
                CURRENT.set(previous);
            }
        }
    }

    /** @return whether semantic evaluation is currently disabled on this thread */
    public static boolean isStructuralOnly() {
        return CURRENT.get() != null;
    }

    /** Records that a semantic constraint was skipped; called by {@link SemanticObjectValidator}. */
    static void recordSkip() {
        Pass pass = CURRENT.get();
        if (pass != null) {
            pass.skipped++;
        }
    }

    private static final class Pass {
        private int skipped;
    }
}
