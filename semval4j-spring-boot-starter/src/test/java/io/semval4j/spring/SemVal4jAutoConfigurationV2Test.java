package io.semval4j.spring;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.semval4j.core.engine.ResiliencePolicy;
import io.semval4j.core.engine.SemanticLimits;
import io.semval4j.core.engine.SemanticValidationEngine;
import io.semval4j.core.model.SemanticRuleDefinition;
import io.semval4j.core.model.SemanticState;
import io.semval4j.core.provider.SemanticDecisionProvider;
import io.semval4j.jakarta.SemanticValidator;
import io.semval4j.test.FakeSemanticDecisionProvider;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** 0.2.0 configuration surface of the starter. Requires the Maven build. */
class SemVal4jAutoConfigurationV2Test {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class, SemVal4jAutoConfiguration.class))
            .withBean(SemanticDecisionProvider.class,
                    () -> FakeSemanticDecisionProvider.builder().defaultProbability(0.9).build())
            .withPropertyValues("semval4j.enabled=true");

    @Test
    void defaultsPreserveTheLegacyBehaviour() {
        runner.run(context -> {
            SemanticValidationEngine engine = context.getBean(SemanticValidationEngine.class);
            assertThat(engine.limits()).isEqualTo(SemanticLimits.unlimited());
            assertThat(engine.resilience().maxAttempts()).isEqualTo(1);
            assertThat(engine.resilience().deadline()).isNull();
            assertThat(engine.resilience().maxConcurrentEvaluations()).isZero();
            assertThat(context).doesNotHaveBean(WebMvcConfigurer.class);
        });
    }

    @Test
    void resilienceAndLimitsAreBound() {
        runner.withPropertyValues(
                        "semval4j.resilience.max-attempts=3",
                        "semval4j.resilience.deadline=2s",
                        "semval4j.resilience.max-concurrent-evaluations=8",
                        "semval4j.resilience.max-queue-wait=50ms",
                        "semval4j.limits.max-rules=4",
                        "semval4j.limits.max-state-characters=1000")
                .run(context -> {
                    SemanticValidationEngine engine = context.getBean(SemanticValidationEngine.class);
                    ResiliencePolicy policy = engine.resilience();
                    assertThat(policy.maxAttempts()).isEqualTo(3);
                    assertThat(policy.deadline()).isEqualTo(Duration.ofSeconds(2));
                    assertThat(policy.maxConcurrentEvaluations()).isEqualTo(8);
                    assertThat(engine.limits()).isEqualTo(new SemanticLimits(4, 1000, 0));
                });
    }

    @Test
    void inconsistentResilienceSettingsFailAtStartup() {
        runner.withPropertyValues("semval4j.resilience.max-attempts=0")
                .run(context -> assertThat(context).hasFailed());
    }

    @Test
    void programmaticSemanticValidatorIsAvailable() {
        runner.run(context -> assertThat(context).hasSingleBean(SemanticValidator.class));
    }

    @Test
    void deterministicFirstRegistersAnMvcValidatorInServletApplications() {
        new WebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class, SemVal4jAutoConfiguration.class))
                .withBean(SemanticDecisionProvider.class,
                        () -> FakeSemanticDecisionProvider.builder().defaultProbability(0.9).build())
                .withPropertyValues("semval4j.enabled=true", "semval4j.validation.order=DETERMINISTIC_FIRST")
                .run(context -> {
                    assertThat(context).hasSingleBean(WebMvcConfigurer.class);
                    assertThat(context.getBean(WebMvcConfigurer.class).getValidator()).isNotNull();
                });
    }

    @Test
    void metricsAreRecordedWhenAMeterRegistryExists() {
        runner.withBean(SimpleMeterRegistry.class, SimpleMeterRegistry::new)
                .run(context -> {
                    context.getBean(SemanticValidationEngine.class).evaluate(SemanticState.of(Map.of("c", "x")),
                            List.of(SemanticRuleDefinition.of("a", "q")));
                    SimpleMeterRegistry registry = context.getBean(SimpleMeterRegistry.class);
                    assertThat(registry.get("semval4j.evaluations").tag("status", "COMPLETED").counter().count())
                            .isEqualTo(1.0);
                    assertThat(registry.get("semval4j.provider.calls").counter().count()).isEqualTo(1.0);
                    assertThat(registry.getMeters()).allSatisfy(meter -> assertThat(meter.getId().getTags())
                            .allSatisfy(tag -> assertThat(tag.getKey()).isIn("status", "verdict", "provider", "outcome")));
                });
    }

    @Test
    void metricsCanBeDisabled() {
        runner.withBean(SimpleMeterRegistry.class, SimpleMeterRegistry::new)
                .withPropertyValues("semval4j.metrics.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(MicrometerSemanticMetrics.class));
    }

    @Test
    void newPropertiesAreRedactedInToString() {
        SemVal4jProperties properties = new SemVal4jProperties(true, "typesafe", "secret-key", "m", null, null);
        assertThat(properties.toString()).doesNotContain("secret-key").contains("resilience");
    }
}
