package io.semval4j.jakarta;

import io.semval4j.core.exception.SemValConfigurationException;
import io.semval4j.core.model.SemanticRuleDefinition;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Converts {@link SemanticValid} declarations into framework-neutral rule
 * definitions. Shared by the Jakarta constraint validator and the
 * programmatic {@link SemanticValidator} so that both read rules identically.
 */
final class SemanticRules {

    private static final ClassValue<Declaration> HIERARCHY = new ClassValue<>() {
        @Override
        protected Declaration computeValue(Class<?> type) {
            return collect(type);
        }
    };

    private SemanticRules() {
    }

    /**
     * Rules and projection declared by one annotation.
     *
     * @param rules   rule definitions in declaration order
     * @param include allow-listed top-level properties, empty for "all non-ignored properties"
     */
    record Declaration(List<SemanticRuleDefinition> rules, Set<String> include) {
        Declaration {
            rules = List.copyOf(rules);
            include = Collections.unmodifiableSet(new LinkedHashSet<>(include));
        }
    }

    static Declaration of(SemanticValid annotation) {
        List<SemanticRuleDefinition> rules = Arrays.stream(annotation.value())
                .map(rule -> new SemanticRuleDefinition(
                        rule.id(), rule.question(), rule.property(),
                        rule.passAt(), rule.failBelow(), rule.uncertain()))
                .toList();
        Set<String> include = new LinkedHashSet<>();
        for (String name : annotation.include()) {
            if (name == null || name.isBlank()) {
                throw new SemValConfigurationException("@SemanticValid.include must not contain blank names");
            }
            include.add(name);
        }
        return new Declaration(rules, include);
    }

    /**
     * Rules declared on the type and its superclasses, merged into one batch (programmatic API).
     * If any level declares no {@code include}, no projection is applied.
     */
    static Declaration forType(Class<?> type) {
        return HIERARCHY.get(type);
    }

    private static Declaration collect(Class<?> type) {
        List<SemanticRuleDefinition> rules = new ArrayList<>();
        Set<String> include = new LinkedHashSet<>();
        boolean projectAll = false;
        boolean found = false;
        for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
            SemanticValid annotation = current.getDeclaredAnnotation(SemanticValid.class);
            if (annotation == null) {
                continue;
            }
            found = true;
            Declaration declaration = of(annotation);
            rules.addAll(declaration.rules());
            if (declaration.include().isEmpty()) {
                projectAll = true;
            } else {
                include.addAll(declaration.include());
            }
        }
        return new Declaration(rules, found && !projectAll ? include : Set.of());
    }
}
