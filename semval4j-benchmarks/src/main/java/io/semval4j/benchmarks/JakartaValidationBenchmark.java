package io.semval4j.benchmarks;

import io.semval4j.core.engine.SemanticValidationEngine;
import io.semval4j.jakarta.DeterministicFirstValidator;
import io.semval4j.jakarta.SemanticEngines;
import io.semval4j.jakarta.SemanticRule;
import io.semval4j.jakarta.SemanticValid;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.openjdk.jmh.annotations.Benchmark;
import org.openjdk.jmh.annotations.BenchmarkMode;
import org.openjdk.jmh.annotations.Fork;
import org.openjdk.jmh.annotations.Measurement;
import org.openjdk.jmh.annotations.Mode;
import org.openjdk.jmh.annotations.OutputTimeUnit;
import org.openjdk.jmh.annotations.Scope;
import org.openjdk.jmh.annotations.Setup;
import org.openjdk.jmh.annotations.State;
import org.openjdk.jmh.annotations.TearDown;
import org.openjdk.jmh.annotations.Warmup;

import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Jakarta Bean Validation path with Hibernate Validator and an in-memory provider (no network):
 * cost of the semantic constraint itself, and of deterministic-first ordering.
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(TimeUnit.MICROSECONDS)
@Warmup(iterations = 5, time = 1)
@Measurement(iterations = 10, time = 1)
@Fork(2)
public class JakartaValidationBenchmark {

    @SemanticValid({@SemanticRule(id = "rating-consistency", question = "Consistent?", property = "comment")})
    public record Review(@NotBlank String comment, @Min(1) @Max(5) int rating) {
    }

    public record PlainReview(@NotBlank String comment, @Min(1) @Max(5) int rating) {
    }

    private final Review valid = new Review("Great phone, I love it", 5);
    private final Review structurallyInvalid = new Review(" ", 9);
    private final PlainReview plainValid = new PlainReview("Great phone, I love it", 5);

    private ValidatorFactory factory;
    private Validator plain;
    private Validator deterministicFirst;

    @Setup
    public void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        plain = factory.getValidator();
        deterministicFirst = DeterministicFirstValidator.wrap(plain);
        SemanticEngines.register(new SemanticValidationEngine(OverheadHarness::answer));
    }

    @TearDown
    public void tearDown() {
        SemanticEngines.clear();
        factory.close();
    }

    /** Baseline: Hibernate Validator on the same shape without any semantic rule. */
    @Benchmark
    public Set<ConstraintViolation<PlainReview>> jakartaOnlyNoSemanticRule() {
        return plain.validate(plainValid);
    }

    @Benchmark
    public Set<ConstraintViolation<Review>> collectAllValidInput() {
        return plain.validate(valid);
    }

    @Benchmark
    public Set<ConstraintViolation<Review>> deterministicFirstValidInput() {
        return deterministicFirst.validate(valid);
    }

    /** Collect-all still calls the (in-memory) provider for structurally invalid input. */
    @Benchmark
    public Set<ConstraintViolation<Review>> collectAllStructurallyInvalidInput() {
        return plain.validate(structurallyInvalid);
    }

    /** Deterministic-first returns after the structural pass: no provider call. */
    @Benchmark
    public Set<ConstraintViolation<Review>> deterministicFirstStructurallyInvalidInput() {
        return deterministicFirst.validate(structurallyInvalid);
    }
}
