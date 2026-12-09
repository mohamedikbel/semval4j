package io.semval4j.core.engine;

import java.util.Collection;
import java.util.Map;

/**
 * Estimates the size of a semantic state without serializing it.
 * Package-private helper of the engine's input limits.
 */
final class StateSize {

    private static final int SCALAR_WEIGHT = 8;
    private static final int MAX_DEPTH = 32;

    private long characters;
    private int longestString;

    private StateSize() {
    }

    static StateSize of(Map<String, Object> values) {
        StateSize size = new StateSize();
        size.visitMap(values, 0);
        return size;
    }

    long characters() {
        return characters;
    }

    int longestString() {
        return longestString;
    }

    private void visit(Object value, int depth) {
        if (value == null) {
            characters += 4;
        } else if (value instanceof CharSequence text) {
            characters += text.length();
            longestString = Math.max(longestString, text.length());
        } else if (depth >= MAX_DEPTH) {
            characters += SCALAR_WEIGHT;
        } else if (value instanceof Map<?, ?> map) {
            visitMap(map, depth + 1);
        } else if (value instanceof Collection<?> collection) {
            for (Object element : collection) {
                visit(element, depth + 1);
            }
        } else if (value instanceof Object[] array) {
            for (Object element : array) {
                visit(element, depth + 1);
            }
        } else {
            characters += SCALAR_WEIGHT;
        }
    }

    private void visitMap(Map<?, ?> map, int depth) {
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            visit(String.valueOf(entry.getKey()), depth);
            visit(entry.getValue(), depth);
        }
    }
}
