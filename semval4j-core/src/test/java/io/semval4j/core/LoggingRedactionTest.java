package io.semval4j.core;

import io.semval4j.core.engine.SemanticValidationEngine;
import io.semval4j.core.exception.SemValProviderException;
import io.semval4j.core.model.FailureCategory;
import io.semval4j.core.model.SemanticAnswer;
import io.semval4j.core.model.SemanticDecisionResult;
import io.semval4j.core.model.SemanticRuleDefinition;
import io.semval4j.core.model.SemanticState;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The engine logs evaluation metadata at DEBUG, never the semantic state or provider content. */
class LoggingRedactionTest {

    private static final String SECRET = "4111-1111-1111-1111";

    @Test
    void debugLogsContainMetadataButNoStateOrExceptionPayload() {
        Logger logger = Logger.getLogger(SemanticValidationEngine.class.getName());
        List<String> lines = new CopyOnWriteArrayList<>();
        Handler handler = new Handler() {
            @Override
            public void publish(LogRecord record) {
                lines.add(new java.util.logging.SimpleFormatter().formatMessage(record));
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        };
        Level previous = logger.getLevel();
        logger.setLevel(Level.ALL);
        logger.addHandler(handler);
        try {
            SemanticState state = SemanticState.of(Map.of("card", SECRET));
            List<SemanticRuleDefinition> rules = List.of(SemanticRuleDefinition.of("a", "q"));
            new SemanticValidationEngine((s, q) -> new SemanticDecisionResult(
                    List.of(new SemanticAnswer("a", 0.9, null)), "t", "m")).evaluate(state, rules);
            new SemanticValidationEngine((s, q) -> {
                throw new SemValProviderException("provider echoed " + s.values(), FailureCategory.UNAVAILABLE);
            }).evaluate(state, rules);
        } finally {
            logger.removeHandler(handler);
            logger.setLevel(previous);
        }
        assertTrue(lines.size() >= 2, "expected one DEBUG line per evaluation");
        assertTrue(lines.stream().anyMatch(line -> line.contains("status=COMPLETED")));
        assertFalse(lines.stream().anyMatch(line -> line.contains(SECRET)), lines.toString());
    }
}
