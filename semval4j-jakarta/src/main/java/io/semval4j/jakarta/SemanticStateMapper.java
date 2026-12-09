package io.semval4j.jakarta;

import io.semval4j.core.exception.SemValConfigurationException;
import io.semval4j.core.exception.SemValException;
import io.semval4j.core.model.SemanticRuleDefinition;
import io.semval4j.core.model.SemanticState;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import java.lang.reflect.RecordComponent;
import java.net.URI;
import java.net.URL;
import java.time.ZoneId;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.TemporalAmount;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Currency;
import java.util.Date;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Converts validated objects (records or JavaBeans) into a {@link SemanticState}
 * using reflection, so no serialization framework leaks into SemVal4j and the
 * privacy rules are applied by SemVal4j itself at every level.
 *
 * <ul>
 *   <li>{@link SemanticIgnore} is honoured on record components, getters and JavaBean fields,
 *   at every nesting level.</li>
 *   <li>An {@code include} allow-list restricts the top-level properties.</li>
 *   <li>Scalars are kept; enums are sent by name; {@code java.time} values, {@code UUID},
 *   {@code URI}, {@code Date}, {@code Locale}, {@code Currency} by {@code toString()}; other
 *   JDK types by {@code toString()}; collections, arrays and maps element by element; other objects
 *   recursively, up to {@value #MAX_DEPTH} levels.</li>
 *   <li>Cyclic graphs and runtime proxies (for example lazy JPA entities) are rejected with an
 *   explicit exception instead of being traversed.</li>
 * </ul>
 *
 * <p>Type metadata is computed once per class and cached.
 */
final class SemanticStateMapper {

    /** Maximum nesting depth of objects, collections and maps below the validated object. */
    static final int MAX_DEPTH = 4;

    private static final ClassValue<TypeMetadata> METADATA = new ClassValue<>() {
        @Override
        protected TypeMetadata computeValue(Class<?> type) {
            return TypeMetadata.of(type);
        }
    };

    private SemanticStateMapper() {
    }

    static SemanticState toSemanticState(Object value) {
        return toSemanticState(value, Set.of());
    }

    /**
     * @param value   the validated object, never {@code null}
     * @param include top-level allow-list; empty means every non-ignored property
     */
    static SemanticState toSemanticState(Object value, Set<String> include) {
        TypeMetadata metadata = metadata(value.getClass());
        for (String name : include) {
            Property property = metadata.properties().get(name);
            if (property == null) {
                throw new SemValConfigurationException("@SemanticValid.include names unknown property '" + name
                        + "' of " + value.getClass().getName());
            }
            if (property.ignored()) {
                throw new SemValConfigurationException("Property '" + name + "' of " + value.getClass().getName()
                        + " is both included and @SemanticIgnore");
            }
        }
        Map<Object, Boolean> path = new IdentityHashMap<>();
        path.put(value, Boolean.TRUE);
        Map<String, Object> values = new LinkedHashMap<>();
        for (Property property : metadata.properties().values()) {
            if (property.ignored() || (!include.isEmpty() && !include.contains(property.name()))) {
                continue;
            }
            values.put(property.name(), convert(property.read(value), 1, path));
        }
        return new SemanticState(values);
    }

    /** Fails when a rule targets a property that does not exist on the validated type. */
    static void checkRuleProperties(Class<?> type, List<SemanticRuleDefinition> rules) {
        TypeMetadata metadata = metadata(type);
        for (SemanticRuleDefinition rule : rules) {
            if (!rule.property().isEmpty() && !metadata.properties().containsKey(rule.property())) {
                throw new SemValConfigurationException("Semantic rule '" + rule.id() + "' targets unknown property '"
                        + rule.property() + "' of " + type.getName());
            }
        }
    }

    private static TypeMetadata metadata(Class<?> type) {
        rejectProxy(type);
        return METADATA.get(type);
    }

    private static Object convert(Object value, int depth, Map<Object, Boolean> path) {
        if (value == null || value instanceof String || value instanceof Number
                || value instanceof Boolean || value instanceof Character) {
            return value;
        }
        if (value instanceof CharSequence text) {
            return text.toString();
        }
        if (value instanceof Enum<?> constant) {
            return constant.name();
        }
        if (value instanceof TemporalAccessor || value instanceof TemporalAmount || value instanceof Date
                || value instanceof UUID || value instanceof URI || value instanceof URL || value instanceof Locale
                || value instanceof Currency || value instanceof ZoneId) {
            return value.toString();
        }
        if (value instanceof Optional<?> optional) {
            return convert(optional.orElse(null), depth, path);
        }
        checkDepth(depth, value);
        if (value instanceof Map<?, ?> map) {
            enter(value, path);
            Map<String, Object> converted = new LinkedHashMap<>();
            map.forEach((k, v) -> converted.put(String.valueOf(k), convert(v, depth + 1, path)));
            path.remove(value);
            return Collections.unmodifiableMap(converted);
        }
        if (value instanceof Collection<?> collection) {
            enter(value, path);
            List<Object> converted = new ArrayList<>(collection.size());
            for (Object element : collection) {
                converted.add(convert(element, depth + 1, path));
            }
            path.remove(value);
            return Collections.unmodifiableList(converted);
        }
        if (value.getClass().isArray()) {
            enter(value, path);
            int length = Array.getLength(value);
            List<Object> converted = new ArrayList<>(length);
            for (int i = 0; i < length; i++) {
                converted.add(convert(Array.get(value, i), depth + 1, path));
            }
            path.remove(value);
            return Collections.unmodifiableList(converted);
        }
        if (isJdkType(value.getClass())) {
            return value.toString();
        }
        TypeMetadata metadata = metadata(value.getClass());
        enter(value, path);
        Map<String, Object> converted = new LinkedHashMap<>();
        for (Property property : metadata.properties().values()) {
            if (!property.ignored()) {
                converted.put(property.name(), convert(property.read(value), depth + 1, path));
            }
        }
        path.remove(value);
        return Collections.unmodifiableMap(converted);
    }

    private static void checkDepth(int depth, Object value) {
        if (depth > MAX_DEPTH) {
            throw new SemValException("Semantic state of type " + value.getClass().getName() + " is nested deeper than "
                    + MAX_DEPTH + " levels. Restrict it with @SemanticValid(include = ...), @SemanticIgnore or a DTO.");
        }
    }

    private static void enter(Object value, Map<Object, Boolean> path) {
        if (path.put(value, Boolean.TRUE) != null) {
            throw new SemValException("Cyclic object graph through " + value.getClass().getName()
                    + " cannot be sent to a Decision Model. Break the cycle with @SemanticIgnore or a DTO.");
        }
    }

    private static boolean isJdkType(Class<?> type) {
        String name = type.getName();
        return name.startsWith("java.") || name.startsWith("javax.") || name.startsWith("jdk.") || name.startsWith("sun.");
    }

    private static void rejectProxy(Class<?> type) {
        String name = type.getName();
        if (Proxy.isProxyClass(type) || name.contains("$HibernateProxy") || name.contains("$$")
                || name.contains("$ByteBuddy$")) {
            throw new SemValException("Type " + name + " looks like a runtime proxy (for example a lazy JPA entity). "
                    + "Semantic validation must not traverse proxies: validate a DTO or restrict the state with "
                    + "@SemanticValid(include = ...) / @SemanticIgnore.");
        }
    }

    /** One readable property. */
    private record Property(String name, Method accessor, boolean ignored) {

        Object read(Object target) {
            try {
                return accessor.invoke(target);
            } catch (ReflectiveOperationException e) {
                throw new SemValException("Cannot read property '" + name + "' of " + target.getClass().getName(), e);
            }
        }
    }

    /** Cached reflective view of a type. */
    private record TypeMetadata(Map<String, Property> properties) {

        static TypeMetadata of(Class<?> type) {
            Map<String, Property> properties = new LinkedHashMap<>();
            if (type.isRecord()) {
                for (RecordComponent component : type.getRecordComponents()) {
                    Method accessor = component.getAccessor();
                    accessor.trySetAccessible();
                    boolean ignored = component.isAnnotationPresent(SemanticIgnore.class)
                            || accessor.isAnnotationPresent(SemanticIgnore.class)
                            || fieldIgnored(type, component.getName());
                    properties.put(component.getName(), new Property(component.getName(), accessor, ignored));
                }
            } else {
                List<Method> getters = new ArrayList<>();
                for (Method method : type.getMethods()) {
                    if (method.getParameterCount() == 0 && method.getReturnType() != void.class
                            && !Modifier.isStatic(method.getModifiers()) && !method.isBridge()
                            && !method.isSynthetic() && propertyName(method) != null) {
                        getters.add(method);
                    }
                }
                getters.sort(Comparator.comparing(SemanticStateMapper::propertyName));
                for (Method getter : getters) {
                    String name = propertyName(getter);
                    getter.trySetAccessible();
                    boolean ignored = getter.isAnnotationPresent(SemanticIgnore.class) || fieldIgnored(type, name);
                    properties.putIfAbsent(name, new Property(name, getter, ignored));
                }
            }
            return new TypeMetadata(Collections.unmodifiableMap(properties));
        }

        private static boolean fieldIgnored(Class<?> type, String name) {
            for (Class<?> current = type; current != null && current != Object.class; current = current.getSuperclass()) {
                for (Field field : current.getDeclaredFields()) {
                    if (field.getName().equals(name)) {
                        return field.isAnnotationPresent(SemanticIgnore.class);
                    }
                }
            }
            return false;
        }
    }

    private static String propertyName(Method method) {
        String name = method.getName();
        if (name.equals("getClass")) {
            return null;
        }
        if (name.startsWith("get") && name.length() > 3) {
            return decapitalize(name.substring(3));
        }
        if (name.startsWith("is") && name.length() > 2
                && (method.getReturnType() == boolean.class || method.getReturnType() == Boolean.class)) {
            return decapitalize(name.substring(2));
        }
        return null;
    }

    private static String decapitalize(String name) {
        if (name.length() > 1 && Character.isUpperCase(name.charAt(0)) && Character.isUpperCase(name.charAt(1))) {
            return name;
        }
        return Character.toLowerCase(name.charAt(0)) + name.substring(1);
    }
}
