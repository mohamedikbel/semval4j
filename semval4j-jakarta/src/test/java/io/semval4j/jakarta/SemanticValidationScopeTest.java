package io.semval4j.jakarta;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SemanticValidationScopeTest {

    @Test
    void scopeIsActiveOnlyInsideTheActionAndRestoredAfterExceptions() {
        assertFalse(SemanticValidationScope.isStructuralOnly());
        assertTrue(SemanticValidationScope.structuralOnly(SemanticValidationScope::isStructuralOnly));
        assertThrows(IllegalStateException.class, () -> SemanticValidationScope.structuralOnly(() -> {
            throw new IllegalStateException("boom");
        }));
        assertFalse(SemanticValidationScope.isStructuralOnly());
    }

    @Test
    void nestedPassesCountSkipsAndRestoreTheOuterScope() {
        SemanticValidationScope.StructuralPass<Integer> outer = SemanticValidationScope.runStructuralPass(() -> {
            SemanticValidationScope.recordSkip();
            SemanticValidationScope.StructuralPass<String> inner = SemanticValidationScope.runStructuralPass(() -> {
                SemanticValidationScope.recordSkip();
                SemanticValidationScope.recordSkip();
                return "x";
            });
            assertEquals(2, inner.skippedSemanticConstraints());
            assertTrue(SemanticValidationScope.isStructuralOnly());
            return 1;
        });
        assertEquals(3, outer.skippedSemanticConstraints());
        assertFalse(SemanticValidationScope.isStructuralOnly());
    }

    @Test
    void recordingOutsideAScopeIsHarmless() {
        SemanticValidationScope.recordSkip();
        assertFalse(SemanticValidationScope.isStructuralOnly());
    }

    @Test
    void scopeDoesNotLeakToOtherThreads() throws Exception {
        boolean[] seen = new boolean[1];
        SemanticValidationScope.structuralOnly(() -> {
            Thread thread = new Thread(() -> seen[0] = SemanticValidationScope.isStructuralOnly());
            thread.start();
            try {
                thread.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            return null;
        });
        assertFalse(seen[0]);
    }
}
