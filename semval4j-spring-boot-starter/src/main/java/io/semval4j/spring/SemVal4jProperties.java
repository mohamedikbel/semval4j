package io.semval4j.spring;

import io.semval4j.core.engine.ResiliencePolicy;
import io.semval4j.core.engine.SemanticLimits;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.ConstructorBinding;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

/**
 * Configuration properties for SemVal4j.
 *
 * <pre>
 * semval4j:
 *   enabled: true
 *   provider: typesafe
 *   api-key: ${TYPESAFE_API_KEY}
 *   model: jev-latest
 *   connect-timeout: 5s          # illustrative defaults, size them from your own measurements
 *   request-timeout: 10s
 *   validation:
 *     order: deterministic-first # default: collect-all (0.1.1 behaviour)
 *   resilience:
 *     max-attempts: 2            # default 1 (no retry)
 *     deadline: 3s               # default none
 *     max-concurrent-evaluations: 32
 *     max-queue-wait: 100ms
 *   limits:
 *     max-rules: 16              # default 0 = unlimited
 *     max-state-characters: 16000
 *     max-string-length: 8000
 *   metrics:
 *     enabled: true              # only effective when Micrometer is on the classpath
 * </pre>
 *
 * Every default preserves the 0.1.1 behaviour.
 *
 * @param enabled           whether semantic validation auto-configuration is active
 * @param provider          provider name; {@code "typesafe"} (Jev) ships with the starter
 * @param apiKey            provider API key; a configuration secret, never logged or serialized
 * @param model             decision model identifier (e.g. {@code "jev-latest"})
 * @param baseUrl           provider endpoint override (mainly for tests and gateways)
 * @param decisionsPath     provider API path override (e.g. {@code "/api/alpha/decisions"} for OpenRouter)
 * @param connectTimeout    HTTP connect timeout of the built-in provider
 * @param requestTimeout    HTTP request timeout of the built-in provider (one attempt)
 * @param allowInsecureHttp allow {@code http://} base URLs for non-loopback hosts (API key in clear text)
 * @param validation        validation ordering
 * @param resilience        retries, deadline and concurrency bound of the engine
 * @param limits            local input and cost limits
 * @param metrics           Micrometer metrics
 */
@ConfigurationProperties("semval4j")
public record SemVal4jProperties(
        @DefaultValue("false") boolean enabled,
        @DefaultValue("typesafe") String provider,
        String apiKey,
        @DefaultValue("jev-latest") String model,
        String baseUrl,
        String decisionsPath,
        @DefaultValue("5s") Duration connectTimeout,
        @DefaultValue("10s") Duration requestTimeout,
        @DefaultValue("false") boolean allowInsecureHttp,
        @DefaultValue Validation validation,
        @DefaultValue Resilience resilience,
        @DefaultValue Limits limits,
        @DefaultValue Metrics metrics) {

    @ConstructorBinding
    public SemVal4jProperties {
        connectTimeout = connectTimeout == null ? Duration.ofSeconds(5) : connectTimeout;
        requestTimeout = requestTimeout == null ? Duration.ofSeconds(10) : requestTimeout;
        validation = validation == null ? new Validation(ValidationOrder.COLLECT_ALL) : validation;
        resilience = resilience == null ? Resilience.defaults() : resilience;
        limits = limits == null ? new Limits(0, 0, 0) : limits;
        metrics = metrics == null ? new Metrics(true) : metrics;
    }

    /**
     * 0.1.1-compatible constructor; every new setting takes its default.
     */
    public SemVal4jProperties(boolean enabled, String provider, String apiKey, String model,
                              String baseUrl, String decisionsPath) {
        this(enabled, provider, apiKey, model, baseUrl, decisionsPath, null, null, false,
                null, null, null, null);
    }

    /** Order in which structural and semantic constraints are evaluated by Spring MVC {@code @Valid}. */
    public enum ValidationOrder {
        /** 0.1.1 behaviour: every constraint is evaluated in one pass; the provider is called even if structural constraints fail. */
        COLLECT_ALL,
        /** Structural constraints first; the provider is called only when they all pass. */
        DETERMINISTIC_FIRST
    }

    /**
     * @param order validation ordering for Spring MVC, default {@code collect-all}
     */
    public record Validation(@DefaultValue("collect-all") ValidationOrder order) {
        public Validation {
            order = order == null ? ValidationOrder.COLLECT_ALL : order;
        }
    }

    /**
     * Engine resilience; see {@link ResiliencePolicy}.
     *
     * @param maxAttempts              total attempts, 1 (default) disables retries
     * @param initialBackoff           first back-off bound
     * @param maxBackoff               maximum back-off; a longer provider {@code Retry-After} stops retrying
     * @param deadline                 overall budget of one evaluation, none by default
     * @param maxConcurrentEvaluations 0 (default) for unbounded
     * @param maxQueueWait             wait for a concurrency slot
     */
    public record Resilience(
            @DefaultValue("1") int maxAttempts,
            @DefaultValue("200ms") Duration initialBackoff,
            @DefaultValue("2s") Duration maxBackoff,
            Duration deadline,
            @DefaultValue("0") int maxConcurrentEvaluations,
            @DefaultValue("0ms") Duration maxQueueWait) {

        static Resilience defaults() {
            return new Resilience(1, Duration.ofMillis(200), Duration.ofSeconds(2), null, 0, Duration.ZERO);
        }

        /** @return the validated core policy (fails fast at startup on inconsistent values) */
        public ResiliencePolicy toPolicy() {
            return new ResiliencePolicy(maxAttempts,
                    initialBackoff == null ? Duration.ZERO : initialBackoff,
                    maxBackoff == null ? Duration.ZERO : maxBackoff,
                    deadline, maxConcurrentEvaluations,
                    maxQueueWait == null ? Duration.ZERO : maxQueueWait);
        }
    }

    /**
     * Local limits; see {@link SemanticLimits}. 0 disables a limit.
     */
    public record Limits(
            @DefaultValue("0") int maxRules,
            @DefaultValue("0") int maxStateCharacters,
            @DefaultValue("0") int maxStringLength) {

        /** @return the validated core limits */
        public SemanticLimits toLimits() {
            return new SemanticLimits(maxRules, maxStateCharacters, maxStringLength);
        }
    }

    /**
     * @param enabled register Micrometer metrics when Micrometer and a {@code MeterRegistry} are present
     */
    public record Metrics(@DefaultValue("true") boolean enabled) {
    }

    /**
     * Redacted rendering: the record-generated {@code toString()} would print
     * the live API key, so it is masked here.
     */
    @Override
    public String toString() {
        return "SemVal4jProperties[enabled=" + enabled
                + ", provider=" + provider
                + ", apiKey=" + (apiKey == null || apiKey.isBlank() ? "<unset>" : "***")
                + ", model=" + model
                + ", baseUrl=" + baseUrl
                + ", decisionsPath=" + decisionsPath
                + ", connectTimeout=" + connectTimeout
                + ", requestTimeout=" + requestTimeout
                + ", allowInsecureHttp=" + allowInsecureHttp
                + ", validation=" + validation
                + ", resilience=" + resilience
                + ", limits=" + limits
                + ", metrics=" + metrics + "]";
    }
}
