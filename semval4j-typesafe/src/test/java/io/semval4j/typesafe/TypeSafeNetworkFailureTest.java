package io.semval4j.typesafe;

import com.sun.net.httpserver.HttpServer;
import io.semval4j.core.engine.ResiliencePolicy;
import io.semval4j.core.engine.SemanticValidationEngine;
import io.semval4j.core.exception.SemValConfigurationException;
import io.semval4j.core.exception.SemValProviderException;
import io.semval4j.core.model.ExecutionStatus;
import io.semval4j.core.model.FailureCategory;
import io.semval4j.core.model.SemanticDecisionResult;
import io.semval4j.core.model.SemanticQuestion;
import io.semval4j.core.model.SemanticRuleDefinition;
import io.semval4j.core.model.SemanticState;
import io.semval4j.core.model.SemanticValidationReport;
import io.semval4j.core.provider.SemanticDecisionProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Network failure classification and strict response validation of the TypeSafe adapter,
 * against a local HTTP server (no credentials, no paid calls).
 */
class TypeSafeNetworkFailureTest {

    private static final List<SemanticQuestion> QUESTIONS = List.of(new SemanticQuestion("a", "q"));
    private static final SemanticState STATE = SemanticState.of(Map.of("comment", "great"));

    private HttpServer server;
    private final AtomicInteger httpCalls = new AtomicInteger();
    private final AtomicReference<String> lastBody = new AtomicReference<>();

    /** A canned HTTP response. */
    private record Reply(int status, String body, Map<String, String> headers, long delayMillis) {
        static Reply of(int status, String body) {
            return new Reply(status, body, Map.of(), 0);
        }
    }

    @AfterEach
    void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private String serve(Reply... replies) throws IOException {
        Deque<Reply> queue = new ArrayDeque<>(List.of(replies));
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext(TypeSafeSemanticProvider.DECISIONS_PATH, exchange -> {
            httpCalls.incrementAndGet();
            lastBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            Reply reply = queue.size() > 1 ? queue.poll() : queue.peek();
            try {
                if (reply.delayMillis() > 0) {
                    Thread.sleep(reply.delayMillis());
                }
                reply.headers().forEach((k, v) -> exchange.getResponseHeaders().set(k, v));
                byte[] bytes = reply.body().getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(reply.status(), bytes.length == 0 ? -1 : bytes.length);
                if (bytes.length > 0) {
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(bytes);
                    }
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (IOException ignored) {
                // client gave up (timeout tests)
            } finally {
                exchange.close();
            }
        });
        server.start();
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    private static SemanticDecisionProvider provider(String baseUrl) {
        return TypeSafeSemanticProvider.builder().baseUrl(baseUrl).apiKey("test-key")
                .requestTimeout(Duration.ofSeconds(2)).build();
    }

    private SemValProviderException failure(Reply reply) throws IOException {
        String baseUrl = serve(reply);
        return assertThrows(SemValProviderException.class, () -> provider(baseUrl).evaluate(STATE, QUESTIONS));
    }

    @Test
    void http429IsRateLimitedWithRetryAfter() throws IOException {
        SemValProviderException e = failure(new Reply(429, "{}", Map.of("Retry-After", "7"), 0));
        assertEquals(FailureCategory.RATE_LIMITED, e.category());
        assertEquals(Duration.ofSeconds(7), e.retryAfter().orElseThrow());
        assertTrue(e.isRetryable());
    }

    @Test
    void retryAfterAsHttpDateIsIgnoredRatherThanMisread() throws IOException {
        SemValProviderException e = failure(new Reply(429, "{}", Map.of("Retry-After", "Wed, 21 Oct 2026 07:28:00 GMT"), 0));
        assertEquals(FailureCategory.RATE_LIMITED, e.category());
        assertTrue(e.retryAfter().isEmpty());
    }

    @Test
    void httpStatusesAreClassified() throws IOException {
        Map<Integer, FailureCategory> expected = new LinkedHashMap<>();
        expected.put(401, FailureCategory.AUTHENTICATION);
        expected.put(403, FailureCategory.AUTHENTICATION);
        expected.put(400, FailureCategory.BAD_REQUEST);
        expected.put(408, FailureCategory.TIMEOUT);
        expected.put(500, FailureCategory.UNAVAILABLE);
        expected.put(503, FailureCategory.UNAVAILABLE);
        expected.put(504, FailureCategory.TIMEOUT);
        expected.put(302, FailureCategory.BAD_REQUEST);
        for (Map.Entry<Integer, FailureCategory> entry : expected.entrySet()) {
            stop();
            SemValProviderException e = failure(new Reply(entry.getKey(), "", Map.of("Location", "http://evil.example/"), 0));
            assertEquals(entry.getValue(), e.category(), "HTTP " + entry.getKey());
        }
    }

    @Test
    void redirectsAreNeverFollowed() throws IOException {
        failure(new Reply(307, "", Map.of("Location", "http://127.0.0.1:1/steal"), 0));
        assertEquals(1, httpCalls.get());
    }

    @Test
    void slowResponseIsATimeoutNotASemanticFailure() throws IOException {
        String baseUrl = serve(new Reply(200, "{\"answers\":{\"a\":{\"type\":\"noul\",\"noul\":0.9}}}", Map.of(), 3_000));
        SemanticDecisionProvider provider = TypeSafeSemanticProvider.builder().baseUrl(baseUrl).apiKey("k")
                .requestTimeout(Duration.ofMillis(300)).build();
        SemValProviderException e = assertThrows(SemValProviderException.class, () -> provider.evaluate(STATE, QUESTIONS));
        assertEquals(FailureCategory.TIMEOUT, e.category());
    }

    @Test
    void unreachableEndpointIsUnavailable() {
        SemanticDecisionProvider provider = TypeSafeSemanticProvider.builder().baseUrl("http://127.0.0.1:1").apiKey("k").build();
        SemValProviderException e = assertThrows(SemValProviderException.class, () -> provider.evaluate(STATE, QUESTIONS));
        assertEquals(FailureCategory.UNAVAILABLE, e.category());
    }

    @Test
    void malformedResponsesAreInvalidResponsesAndNeverScores() throws IOException {
        List<String> bodies = List.of(
                "not json at all",
                "{}",
                "{\"answers\":[]}",
                "{\"answers\":{\"a\":{\"type\":\"noul\",\"noul\":\"oops\"}}}",
                "{\"answers\":{\"a\":{\"type\":\"noul\",\"noul\":1.5}}}",
                "{\"answers\":{\"a\":{\"type\":\"noul\",\"noul\":-0.1}}}",
                "{\"answers\":{\"a\":{\"type\":\"noul\"}}}",
                "{\"answers\":{\"a\":{\"type\":\"choice\",\"choice\":\"x\"}}}",
                "{\"answers\":{\"a\":{\"type\":\"noul\",\"noul\":0.1},\"a\":{\"type\":\"noul\",\"noul\":0.9}}}");
        for (String body : bodies) {
            stop();
            SemValProviderException e = failure(Reply.of(200, body));
            assertEquals(FailureCategory.INVALID_RESPONSE, e.category(), body);
            assertFalse(e.getMessage().contains("oops"), "messages must not echo provider payloads");
        }
    }

    @Test
    void oversizedResponseIsRejected() throws IOException {
        String huge = "{\"answers\":{\"a\":{\"type\":\"noul\",\"noul\":0.9}},\"pad\":\""
                + "x".repeat(TypeSafeJevDecisionModel.MAX_RESPONSE_BYTES) + "\"}";
        assertEquals(FailureCategory.INVALID_RESPONSE, failure(Reply.of(200, huge)).category());
    }

    @Test
    void nullStateValuesAreSentAsJsonNull() throws IOException {
        String baseUrl = serve(Reply.of(200, "{\"answers\":{\"a\":{\"type\":\"noul\",\"noul\":0.9}}}"));
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("comment", null);
        SemanticDecisionResult result = provider(baseUrl).evaluate(SemanticState.of(values), QUESTIONS);
        assertEquals("typesafe", result.provider());
        assertTrue(lastBody.get().contains("\"comment\":null"));
    }

    @Test
    void engineRetriesATransient503ThenSucceeds() throws IOException {
        String baseUrl = serve(Reply.of(503, ""), Reply.of(200, "{\"answers\":{\"a\":{\"type\":\"noul\",\"noul\":0.9}}}"));
        SemanticValidationEngine engine = SemanticValidationEngine.builder(provider(baseUrl))
                .resilience(ResiliencePolicy.builder().maxAttempts(2)
                        .backoff(Duration.ofMillis(10), Duration.ofMillis(50)).build())
                .build();

        SemanticValidationReport report = engine.evaluate(STATE, List.of(SemanticRuleDefinition.of("a", "q")));

        assertEquals(ExecutionStatus.COMPLETED, report.status());
        assertEquals(2, report.attempts());
        assertEquals(2, httpCalls.get());
        assertEquals("typesafe", report.provider());
    }

    @Test
    void engineDoesNotRetryAuthenticationFailures() throws IOException {
        String baseUrl = serve(Reply.of(401, ""));
        SemanticValidationEngine engine = SemanticValidationEngine.builder(provider(baseUrl))
                .resilience(ResiliencePolicy.builder().maxAttempts(3).build()).build();
        SemanticValidationReport report = engine.evaluate(STATE, List.of(SemanticRuleDefinition.of("a", "q")));
        assertEquals(ExecutionStatus.PROVIDER_ERROR, report.status());
        assertEquals(FailureCategory.AUTHENTICATION, report.failureCategory());
        assertEquals(1, httpCalls.get());
    }

    @Test
    void plainHttpToRemoteHostsIsRefusedUnlessExplicitlyAllowed() {
        assertThrows(SemValConfigurationException.class,
                () -> TypeSafeSemanticProvider.builder().baseUrl("http://gateway.example.com").apiKey("k").build());
        TypeSafeSemanticProvider.builder().baseUrl("http://gateway.example.com").apiKey("k").allowInsecureHttp(true).build();
        TypeSafeSemanticProvider.builder().baseUrl("http://localhost:8080").apiKey("k").build();
        TypeSafeSemanticProvider.builder().baseUrl("http://[::1]:8080").apiKey("k").build();
        TypeSafeSemanticProvider.builder().baseUrl("https://api.typesafe.ai").apiKey("k").build();
    }

    @Test
    void unsafeEndpointShapesAreRefused() {
        for (String url : List.of("https://user:pass@api.typesafe.ai", "https://api.typesafe.ai?x=1",
                "https://api.typesafe.ai#f", "ftp://api.typesafe.ai", "file:///etc/passwd", "api.typesafe.ai")) {
            assertThrows(SemValConfigurationException.class,
                    () -> TypeSafeSemanticProvider.builder().baseUrl(url).apiKey("k").build(), url);
        }
        assertThrows(SemValConfigurationException.class,
                () -> TypeSafeSemanticProvider.builder().apiKey("k").decisionsPath("v1").build());
    }

    @Test
    void invalidTimeoutsAreRefused() {
        assertThrows(SemValConfigurationException.class,
                () -> TypeSafeSemanticProvider.builder().apiKey("k").requestTimeout(Duration.ZERO).build());
    }

    @Test
    void constructionOpensNoConnection() throws IOException {
        String baseUrl = serve(Reply.of(200, "{}"));
        provider(baseUrl);
        assertEquals(0, httpCalls.get());
    }
}
