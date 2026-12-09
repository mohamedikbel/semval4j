package io.semval4j.jakarta;

import io.semval4j.core.exception.SemValConfigurationException;
import io.semval4j.core.exception.SemValException;
import io.semval4j.core.model.SemanticRuleDefinition;
import io.semval4j.core.model.SemanticState;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Privacy and robustness of the state sent to the provider. */
class SemanticStateMapperPrivacyTest {

    public record Card(String holder, @SemanticIgnore String number) {
    }

    public record Customer(String name, @SemanticIgnore String password, Card card) {
    }

    public record Order(String comment, Customer customer, List<Card> cards, Map<String, Card> byLabel) {
    }

    enum Status { OPEN }

    public record Mixed(String text, Status status, LocalDate date, Optional<String> maybe, Integer missing,
                        int[] scores) {
    }

    /** JavaBean with @SemanticIgnore on the field only. */
    public static class Account {
        private final String email;
        @SemanticIgnore
        private final String apiToken;

        public Account(String email, String apiToken) {
            this.email = email;
            this.apiToken = apiToken;
        }

        public String getEmail() {
            return email;
        }

        public String getApiToken() {
            return apiToken;
        }
    }

    public static class Node {
        private Node next;

        public Node getNext() {
            return next;
        }
    }

    public record Deep(Object value) {
    }

    @Test
    void ignoredFieldsNeverAppearAtAnyNestingLevel() {
        Card card = new Card("Ada", "4111-1111-1111-1111");
        Map<String, Card> byLabel = new LinkedHashMap<>();
        byLabel.put("main", card);
        Order order = new Order("nice", new Customer("Ada", "s3cr3t", card), List.of(card), byLabel);

        SemanticState state = SemanticStateMapper.toSemanticState(order);
        String rendered = state.values().toString();

        assertFalse(rendered.contains("s3cr3t"), rendered);
        assertFalse(rendered.contains("4111"), rendered);
        assertTrue(rendered.contains("Ada"));
        @SuppressWarnings("unchecked")
        Map<String, Object> customer = (Map<String, Object>) state.values().get("customer");
        assertFalse(customer.containsKey("password"));
    }

    @Test
    void fieldLevelIgnoreIsHonouredOnJavaBeans() {
        SemanticState state = SemanticStateMapper.toSemanticState(new Account("a@example.com", "tok-123"));
        assertEquals(Set.of("email"), state.values().keySet());
    }

    @Test
    void includeAllowListSendsOnlyListedProperties() {
        Order order = new Order("nice", new Customer("Ada", "pw", new Card("Ada", "4111")), List.of(), Map.of());
        SemanticState state = SemanticStateMapper.toSemanticState(order, Set.of("comment"));
        assertEquals(Map.of("comment", "nice"), state.values());
    }

    @Test
    void unknownOrContradictoryIncludeIsAConfigurationError() {
        Customer customer = new Customer("Ada", "pw", null);
        assertThrows(SemValConfigurationException.class,
                () -> SemanticStateMapper.toSemanticState(customer, Set.of("nmae")));
        assertThrows(SemValConfigurationException.class,
                () -> SemanticStateMapper.toSemanticState(customer, Set.of("password")));
    }

    @Test
    void valuesAreConvertedWithoutJackson() {
        Mixed mixed = new Mixed("t", Status.OPEN, LocalDate.of(2026, 12, 9), Optional.of("x"), null, new int[]{1, 2});
        Map<String, Object> values = SemanticStateMapper.toSemanticState(mixed).values();
        assertEquals("OPEN", values.get("status"));
        assertEquals("2026-12-09", values.get("date"));
        assertEquals("x", values.get("maybe"));
        assertNull(values.get("missing"));
        assertTrue(values.containsKey("missing"));
        assertEquals(List.of(1, 2), values.get("scores"));
    }

    @Test
    void cyclicGraphsAreRejectedExplicitly() {
        Node node = new Node();
        node.next = node;
        assertThrows(SemValException.class, () -> SemanticStateMapper.toSemanticState(node));
    }

    @Test
    void sharedButAcyclicReferencesAreAllowed() {
        Card card = new Card("Ada", "4111");
        Order order = new Order("c", new Customer("Ada", "pw", card), List.of(card, card), Map.of());
        assertEquals(2, ((List<?>) SemanticStateMapper.toSemanticState(order).values().get("cards")).size());
    }

    @Test
    void excessiveNestingIsRejected() {
        Object value = "leaf";
        for (int i = 0; i < SemanticStateMapper.MAX_DEPTH + 1; i++) {
            List<Object> wrapper = new ArrayList<>();
            wrapper.add(value);
            value = wrapper;
        }
        Deep deep = new Deep(value);
        assertThrows(SemValException.class, () -> SemanticStateMapper.toSemanticState(deep));
    }

    @Test
    void runtimeProxiesAreNotTraversed() {
        Runnable proxy = (Runnable) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{Runnable.class},
                (p, m, a) -> null);
        assertThrows(SemValException.class, () -> SemanticStateMapper.toSemanticState(proxy));
    }

    @Test
    void rulesTargetingUnknownPropertiesAreRejected() {
        List<SemanticRuleDefinition> rules = List.of(
                new SemanticRuleDefinition("r", "q", "coment", 0.85, 0.2, null));
        assertThrows(SemValConfigurationException.class,
                () -> SemanticStateMapper.checkRuleProperties(Order.class, rules));
        SemanticStateMapper.checkRuleProperties(Order.class,
                List.of(new SemanticRuleDefinition("r", "q", "comment", 0.85, 0.2, null)));
    }
}
