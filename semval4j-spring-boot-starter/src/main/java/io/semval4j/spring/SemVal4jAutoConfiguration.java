package io.semval4j.spring;

import io.semval4j.core.engine.SemanticEvaluationListener;
import io.semval4j.core.engine.SemanticValidationEngine;
import io.semval4j.core.exception.SemValConfigurationException;
import io.semval4j.core.provider.SemanticDecisionProvider;
import io.semval4j.jakarta.SemanticEngines;
import io.semval4j.jakarta.SemanticValidator;
import io.semval4j.typesafe.TypeSafeSemanticProvider;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

/**
 * Wires SemVal4j into a Spring Boot application.
 *
 * <ul>
 *   <li>Creates a default {@link SemanticDecisionProvider} unless the application
 *   provides its own bean (back-off). No connection is opened at startup.</li>
 *   <li>Creates the {@link SemanticValidationEngine} with the configured limits and resilience
 *   policy, every {@link SemanticEvaluationListener} bean, and publishes it so the
 *   Jakarta {@code ConstraintValidator} picks it up under {@code @Valid}.</li>
 *   <li>Exposes a programmatic {@link SemanticValidator} for application services.</li>
 *   <li>Optionally makes Spring MVC validation deterministic-first and records Micrometer metrics.</li>
 *   <li>Fails fast at startup when the provider is enabled but required
 *   credentials are missing, or when limits / resilience settings are inconsistent.</li>
 * </ul>
 */
@AutoConfiguration(afterName = {
        "org.springframework.boot.autoconfigure.validation.ValidationAutoConfiguration",
        "org.springframework.boot.actuate.autoconfigure.metrics.CompositeMeterRegistryAutoConfiguration"
})
@EnableConfigurationProperties(SemVal4jProperties.class)
@ConditionalOnProperty(prefix = "semval4j", name = "enabled", havingValue = "true")
@Import({SemVal4jMetricsConfiguration.class, SemVal4jWebMvcConfiguration.class})
public class SemVal4jAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    SemanticDecisionProvider semanticDecisionProvider(SemVal4jProperties properties) {
        if (properties.apiKey() == null || properties.apiKey().isBlank()) {
            throw new SemValConfigurationException(
                    "semval4j.api-key is required when semval4j.provider=" + properties.provider() + ". "
                            + "Set it via configuration (e.g. semval4j.api-key=${PROVIDER_API_KEY}).");
        }
        return switch (properties.provider()) {
            case "typesafe" -> {
                TypeSafeSemanticProvider.Builder builder = TypeSafeSemanticProvider.builder()
                        .apiKey(properties.apiKey())
                        .model(properties.model())
                        .connectTimeout(properties.connectTimeout())
                        .requestTimeout(properties.requestTimeout())
                        .allowInsecureHttp(properties.allowInsecureHttp());
                if (properties.baseUrl() != null && !properties.baseUrl().isBlank()) {
                    builder.baseUrl(properties.baseUrl());
                }
                if (properties.decisionsPath() != null && !properties.decisionsPath().isBlank()) {
                    builder.decisionsPath(properties.decisionsPath());
                }
                yield builder.build();
            }
            default -> throw new SemValConfigurationException(
                    "Unknown semval4j.provider: '" + properties.provider()
                            + "'. Supported values: [typesafe]. "
                            + "Provide your own SemanticDecisionProvider bean for custom providers.");
        };
    }

    @Bean
    @ConditionalOnMissingBean
    SemanticValidationEngine semanticValidationEngine(SemanticDecisionProvider provider,
                                                      SemVal4jProperties properties,
                                                      ObjectProvider<SemanticEvaluationListener> listeners) {
        SemanticValidationEngine.Builder builder = SemanticValidationEngine.builder(provider)
                .limits(properties.limits().toLimits())
                .resilience(properties.resilience().toPolicy());
        listeners.orderedStream().forEach(builder::listener);
        return builder.build();
    }

    @Bean
    @ConditionalOnMissingBean
    SemanticValidator semanticValidator(SemanticValidationEngine engine,
                                        ObjectProvider<jakarta.validation.Validator> validator) {
        return new SemanticValidator(engine, validator.getIfUnique());
    }

    @Bean
    SemanticEngineRegistrar semanticEngineRegistrar(SemanticValidationEngine engine) {
        return new SemanticEngineRegistrar(engine);
    }

    /**
     * Publishes the engine to the Jakarta integration point so
     * {@code SemanticObjectValidator} can resolve it without being a Spring bean.
     * Clears the registry when the context closes to avoid leaking a stale
     * engine across contexts (test suites, devtools restarts).
     */
    static final class SemanticEngineRegistrar implements DisposableBean {

        SemanticEngineRegistrar(SemanticValidationEngine engine) {
            SemanticEngines.register(engine);
        }

        @Override
        public void destroy() {
            SemanticEngines.clear();
        }
    }
}
