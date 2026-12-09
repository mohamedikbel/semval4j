package io.semval4j.spring;

import io.semval4j.jakarta.DeterministicFirstValidator;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionOutcome;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.autoconfigure.condition.SpringBootCondition;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Conditional;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.validation.beanvalidation.SpringValidatorAdapter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Makes Spring MVC {@code @Valid} deterministic-first when
 * {@code semval4j.validation.order=deterministic-first}: the MVC validator becomes a
 * {@link DeterministicFirstValidator} around the application's Jakarta validator, so structurally
 * invalid request bodies are rejected without any provider call.
 *
 * <p>This is explicit opt-in: by default MVC validation is untouched. Spring allows only one
 * {@code WebMvcConfigurer} to supply a validator; if the application already supplies one, wrap it
 * yourself with {@code DeterministicFirstValidator.wrap(...)} instead of enabling this property.
 * Method validation ({@code @Validated} services) and JPA lifecycle validation are not affected.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass(name = "org.springframework.web.servlet.config.annotation.WebMvcConfigurer")
@Conditional(SemVal4jWebMvcConfiguration.OnDeterministicFirst.class)
class SemVal4jWebMvcConfiguration {

    @Bean
    WebMvcConfigurer semval4jDeterministicFirstMvcValidator(ObjectProvider<jakarta.validation.Validator> validator) {
        return new WebMvcConfigurer() {
            @Override
            public org.springframework.validation.Validator getValidator() {
                jakarta.validation.Validator delegate = validator.getIfUnique();
                if (delegate == null) {
                    throw new IllegalStateException("semval4j.validation.order=deterministic-first requires a single "
                            + "jakarta.validation.Validator bean (add spring-boot-starter-validation)");
                }
                return new SpringValidatorAdapter(DeterministicFirstValidator.wrap(delegate));
            }
        };
    }

    /** Matches when {@code semval4j.validation.order} binds to {@code DETERMINISTIC_FIRST}, in any relaxed form. */
    static final class OnDeterministicFirst extends SpringBootCondition {

        @Override
        public ConditionOutcome getMatchOutcome(ConditionContext context, AnnotatedTypeMetadata metadata) {
            SemVal4jProperties.ValidationOrder order = Binder.get(context.getEnvironment())
                    .bind("semval4j.validation.order", SemVal4jProperties.ValidationOrder.class)
                    .orElse(SemVal4jProperties.ValidationOrder.COLLECT_ALL);
            return order == SemVal4jProperties.ValidationOrder.DETERMINISTIC_FIRST
                    ? ConditionOutcome.match("semval4j.validation.order is deterministic-first")
                    : ConditionOutcome.noMatch("semval4j.validation.order is " + order);
        }
    }
}
