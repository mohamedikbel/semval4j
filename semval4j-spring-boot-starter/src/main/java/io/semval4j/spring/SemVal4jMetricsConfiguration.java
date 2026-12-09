package io.semval4j.spring;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers {@link MicrometerSemanticMetrics} when Micrometer is on the classpath and a
 * {@link MeterRegistry} bean exists. Micrometer stays an optional dependency.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnClass(name = "io.micrometer.core.instrument.MeterRegistry")
@ConditionalOnProperty(prefix = "semval4j.metrics", name = "enabled", havingValue = "true", matchIfMissing = true)
class SemVal4jMetricsConfiguration {

    @Bean
    @ConditionalOnBean(MeterRegistry.class)
    MicrometerSemanticMetrics semval4jMicrometerMetrics(MeterRegistry registry) {
        return new MicrometerSemanticMetrics(registry);
    }
}
