package io.semval4j.typesafe;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.semval4j.core.exception.SemValConfigurationException;
import io.semval4j.core.exception.SemValProviderException;
import io.semval4j.core.model.FailureCategory;
import io.semval4j.langchain4j.DecisionAnswer;
import io.semval4j.langchain4j.DecisionModel;
import io.semval4j.langchain4j.DecisionRequest;
import io.semval4j.langchain4j.DecisionResponse;

import java.io.IOException;
import java.io.InputStream;
import java.net.ConnectException;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * HTTP binding of the real Jev Decision Model (TypeSafe AI) through the
 * System One API. The default endpoint is the official TypeSafe surface
 * ({@code https://api.typesafe.ai/v1/systemone}); OpenRouter
 * ({@code /api/alpha/decisions}) can be used by overriding base URL and path.
 *
 * <p>Wire format (one request per validated object, all questions batched,
 * every question is a {@code noul} primitive - probability that a statement
 * is true):
 *
 * <pre>
 * POST {baseUrl}{/v1/systemone}
 * Authorization: Bearer &lt;apiKey&gt;
 * Content-Type: application/json
 * {
 *   "model": "jev-latest",
 *   "state": { ...object properties... },
 *   "questions": {
 *     "rating-consistency": {
 *       "type": "noul",
 *       "instructions": "Is the sentiment of the review consistent with the numeric rating?"
 *     }
 *   }
 * }
 *
 * 200 OK
 * { "answers": { "rating-consistency": { "type": "noul", "noul": 0.96 } } }
 * </pre>
 *
 * <p>Network behaviour:
 * <ul>
 *   <li>Connect and request timeouts are enforced here; retries are <em>not</em> (the engine's
 *   {@code ResiliencePolicy} owns them, to avoid nested retry layers).</li>
 *   <li>Redirects are never followed. Plain HTTP is refused for non-loopback hosts unless
 *   explicitly allowed.</li>
 *   <li>Responses larger than {@value #MAX_RESPONSE_BYTES} bytes are rejected.</li>
 *   <li>Failures are classified ({@link FailureCategory}); HTTP 429 carries {@code Retry-After}
 *   when the provider sends it in seconds.</li>
 * </ul>
 *
 * <p>The API key is only used for the Authorization header: it is never serialized into the
 * request body and never logged. The semantic state and provider responses are never logged and
 * never copied into exception messages. The underlying {@link HttpClient} is thread-safe and
 * reused across calls.
 */
public final class TypeSafeJevDecisionModel implements DecisionModel {

    /** Maximum accepted size of a provider response body. */
    public static final int MAX_RESPONSE_BYTES = 1024 * 1024;

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final URI decisionsUri;
    private final String apiKey;
    private final String model;
    private final Duration requestTimeout;

    TypeSafeJevDecisionModel(String baseUrl, String apiKey, String model,
                             Duration connectTimeout, Duration requestTimeout, String decisionsPath) {
        this(baseUrl, apiKey, model, connectTimeout, requestTimeout, decisionsPath, false);
    }

    TypeSafeJevDecisionModel(String baseUrl, String apiKey, String model,
                             Duration connectTimeout, Duration requestTimeout, String decisionsPath,
                             boolean allowInsecureHttp) {
        Objects.requireNonNull(baseUrl, "baseUrl must not be null");
        if (apiKey == null || apiKey.isBlank()) {
            throw new SemValProviderException("TypeSafe provider requires a non-blank API key",
                    FailureCategory.AUTHENTICATION);
        }
        this.apiKey = apiKey;
        this.model = model;
        this.decisionsUri = endpoint(baseUrl, Objects.requireNonNull(decisionsPath, "decisionsPath must not be null"),
                allowInsecureHttp);
        this.requestTimeout = positive(requestTimeout, "requestTimeout");
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(positive(connectTimeout, "connectTimeout"))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        this.objectMapper = new ObjectMapper();
        this.objectMapper.enable(JsonParser.Feature.STRICT_DUPLICATE_DETECTION);
    }

    /** @return the resolved endpoint (useful for diagnostics; contains no credentials) */
    URI decisionsUri() {
        return decisionsUri;
    }

    @Override
    public DecisionResponse decide(DecisionRequest request) {
        String body = serialize(request);
        HttpRequest httpRequest = HttpRequest.newBuilder(decisionsUri)
                .timeout(requestTimeout)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<InputStream> response;
        try {
            response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofInputStream());
        } catch (HttpConnectTimeoutException e) {
            // Raised by the JDK both for connectTimeout and when the request timeout expires while connecting.
            throw new SemValProviderException("TypeSafe connection timed out", FailureCategory.TIMEOUT, e);
        } catch (HttpTimeoutException e) {
            throw new SemValProviderException("TypeSafe request timed out", FailureCategory.TIMEOUT, e);
        } catch (ConnectException | UnknownHostException e) {
            throw new SemValProviderException("TypeSafe endpoint unreachable", FailureCategory.UNAVAILABLE, e);
        } catch (IOException e) {
            throw new SemValProviderException("TypeSafe decision call failed (I/O)", FailureCategory.UNAVAILABLE, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SemValProviderException("TypeSafe decision call interrupted", FailureCategory.CANCELLED, e);
        }

        try (InputStream in = response.body()) {
            int status = response.statusCode();
            if (status / 100 != 2) {
                throw httpFailure(status, response);
            }
            return deserialize(readBounded(in));
        } catch (IOException e) {
            throw new SemValProviderException("TypeSafe response could not be read", FailureCategory.UNAVAILABLE, e);
        }
    }

    private static SemValProviderException httpFailure(int status, HttpResponse<?> response) {
        String message = "TypeSafe decision call failed with HTTP " + status;
        if (status == 429) {
            return new SemValProviderException(message, FailureCategory.RATE_LIMITED,
                    retryAfter(response).orElse(null), null);
        }
        if (status == 401 || status == 403) {
            return new SemValProviderException(message, FailureCategory.AUTHENTICATION);
        }
        if (status == 408 || status == 504) {
            return new SemValProviderException(message, FailureCategory.TIMEOUT);
        }
        if (status >= 500) {
            return new SemValProviderException(message, FailureCategory.UNAVAILABLE);
        }
        if (status / 100 == 3) {
            return new SemValProviderException(message + " (redirects are not followed)", FailureCategory.BAD_REQUEST);
        }
        return new SemValProviderException(message, FailureCategory.BAD_REQUEST);
    }

    /** Parses {@code Retry-After} expressed in delta-seconds; HTTP-date values are ignored. */
    static java.util.Optional<Duration> retryAfter(HttpResponse<?> response) {
        return response.headers().firstValue("Retry-After").flatMap(value -> {
            try {
                long seconds = Long.parseLong(value.trim());
                return seconds >= 0 ? java.util.Optional.of(Duration.ofSeconds(seconds)) : java.util.Optional.empty();
            } catch (NumberFormatException e) {
                return java.util.Optional.empty();
            }
        });
    }

    private static byte[] readBounded(InputStream in) throws IOException {
        byte[] bytes = in.readNBytes(MAX_RESPONSE_BYTES + 1);
        if (bytes.length > MAX_RESPONSE_BYTES) {
            throw new SemValProviderException("TypeSafe response exceeds " + MAX_RESPONSE_BYTES + " bytes",
                    FailureCategory.INVALID_RESPONSE);
        }
        return bytes;
    }

    private String serialize(DecisionRequest request) {
        try {
            ObjectNode root = objectMapper.createObjectNode();
            root.put("model", request.model() != null ? request.model() : model);
            root.set("state", objectMapper.valueToTree(request.state()));
            ObjectNode questions = root.putObject("questions");
            request.questions().forEach(q -> {
                ObjectNode question = questions.putObject(q.id());
                question.put("type", "noul");
                question.put("instructions", q.question());
            });
            return objectMapper.writeValueAsString(root);
        } catch (IOException | IllegalArgumentException e) {
            throw new SemValProviderException("Cannot serialize decision request", FailureCategory.BAD_REQUEST, e);
        }
    }

    private DecisionResponse deserialize(byte[] body) {
        JsonNode root;
        try {
            root = objectMapper.readTree(new String(body, StandardCharsets.UTF_8));
        } catch (IOException e) {
            // The parser message may quote response content: keep it out of our message.
            throw new SemValProviderException("TypeSafe response is not valid JSON", FailureCategory.INVALID_RESPONSE);
        }
        if (root == null || !root.path("answers").isObject()) {
            throw new SemValProviderException("TypeSafe response has no 'answers' object", FailureCategory.INVALID_RESPONSE);
        }
        List<DecisionAnswer> result = new ArrayList<>();
        Iterator<Map.Entry<String, JsonNode>> fields = root.get("answers").fields();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> entry = fields.next();
            JsonNode answer = entry.getValue();
            JsonNode score = answer.path("noul");
            if (!"noul".equals(answer.path("type").asText()) || !score.isNumber()) {
                throw new SemValProviderException("TypeSafe answer for '" + entry.getKey() + "' is not a numeric noul answer",
                        FailureCategory.INVALID_RESPONSE);
            }
            double value = score.doubleValue();
            if (!Double.isFinite(value) || value < 0.0 || value > 1.0) {
                throw new SemValProviderException("TypeSafe answer for '" + entry.getKey() + "' is outside [0, 1]",
                        FailureCategory.INVALID_RESPONSE);
            }
            result.add(new DecisionAnswer(entry.getKey(), value));
        }
        return new DecisionResponse(result);
    }

    static URI endpoint(String baseUrl, String decisionsPath, boolean allowInsecureHttp) {
        String base = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        if (!decisionsPath.startsWith("/")) {
            throw new SemValConfigurationException("decisionsPath must start with '/'");
        }
        URI uri;
        try {
            uri = URI.create(base + decisionsPath);
        } catch (IllegalArgumentException e) {
            throw new SemValConfigurationException("Invalid TypeSafe base URL or path", e);
        }
        String scheme = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
        if (uri.getHost() == null || !(scheme.equals("https") || scheme.equals("http"))) {
            throw new SemValConfigurationException("TypeSafe base URL must be an absolute http(s) URL");
        }
        if (uri.getRawUserInfo() != null || uri.getRawQuery() != null || uri.getRawFragment() != null) {
            throw new SemValConfigurationException("TypeSafe base URL must not contain user info, query or fragment");
        }
        if (scheme.equals("http") && !allowInsecureHttp && !isLoopback(uri.getHost())) {
            throw new SemValConfigurationException("Refusing plain-HTTP TypeSafe endpoint for non-loopback host '"
                    + uri.getHost() + "': the API key would travel unencrypted. Use https or allowInsecureHttp(true).");
        }
        return uri;
    }

    private static boolean isLoopback(String host) {
        String h = host.startsWith("[") && host.endsWith("]") ? host.substring(1, host.length() - 1) : host;
        if (h.equalsIgnoreCase("localhost")) {
            return true;
        }
        if (!h.matches("[0-9.]+") && !h.contains(":")) {
            return false; // never resolve DNS names here
        }
        try {
            return InetAddress.getByName(h).isLoopbackAddress();
        } catch (UnknownHostException e) {
            return false;
        }
    }

    private static Duration positive(Duration value, String name) {
        Objects.requireNonNull(value, name + " must not be null");
        if (value.isNegative() || value.isZero()) {
            throw new SemValConfigurationException(name + " must be positive");
        }
        return value;
    }
}
