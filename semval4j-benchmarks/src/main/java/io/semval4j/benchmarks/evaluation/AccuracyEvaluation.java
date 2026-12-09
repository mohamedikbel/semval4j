package io.semval4j.benchmarks.evaluation;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.semval4j.core.engine.SemanticValidationEngine;
import io.semval4j.core.model.SemanticAnswer;
import io.semval4j.core.model.SemanticDecisionResult;
import io.semval4j.core.model.SemanticRuleDefinition;
import io.semval4j.core.model.SemanticRuleResult;
import io.semval4j.core.model.SemanticState;
import io.semval4j.core.model.SemanticValidationReport;
import io.semval4j.core.policy.UncertainPolicy;
import io.semval4j.core.provider.SemanticDecisionProvider;
import io.semval4j.typesafe.TypeSafeSemanticProvider;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Runs the evaluation dataset through a provider and writes machine-readable results.
 *
 * <pre>
 * java ... AccuracyEvaluation keyword-baseline [passAt] [failBelow] [outputDir]
 * TYPESAFE_API_KEY=... java ... AccuracyEvaluation typesafe [passAt] [failBelow] [outputDir]
 * </pre>
 *
 * <p>{@code keyword-baseline} is a trivial offline stand-in used to check the pipeline; its numbers say
 * nothing about any Decision Model. With {@code typesafe} and no API key the run is reported as
 * NOT EXECUTED. Results are written per split, per slice, with run metadata.
 */
public final class AccuracyEvaluation {

    static final String DATASET = "/datasets/semantic-validation-eval-v1.jsonl";

    private AccuracyEvaluation() {
    }

    public static void main(String[] args) throws IOException {
        String providerName = args.length > 0 ? args[0] : "keyword-baseline";
        double passAt = args.length > 1 ? Double.parseDouble(args[1]) : SemanticRuleDefinition.DEFAULT_PASS_AT;
        double failBelow = args.length > 2 ? Double.parseDouble(args[2]) : SemanticRuleDefinition.DEFAULT_FAIL_BELOW;
        Path outputDir = Path.of(args.length > 3 ? args[3] : "target/evaluation");

        SemanticDecisionProvider provider = provider(providerName);
        if (provider == null) {
            System.out.println("NOT EXECUTED: provider '" + providerName + "' needs credentials (TYPESAFE_API_KEY).");
            return;
        }
        List<EvaluationCase> cases = load();
        SemanticValidationEngine engine = new SemanticValidationEngine(provider);

        Map<String, List<Metrics.Prediction>> groups = new LinkedHashMap<>();
        List<String> rows = new ArrayList<>();
        int technicalFailures = 0;
        for (EvaluationCase c : cases) {
            SemanticRuleDefinition rule = new SemanticRuleDefinition("q", c.question(), "", passAt, failBelow,
                    UncertainPolicy.ERROR);
            SemanticValidationReport report = engine.evaluate(SemanticState.of(c.state()), List.of(rule), c.id());
            if (!report.isCompleted()) {
                technicalFailures++;
                rows.add(String.format(Locale.ROOT, "{\"id\":\"%s\",\"status\":\"%s\"}", c.id(), report.status()));
                continue;
            }
            SemanticRuleResult result = report.results().get(0);
            Metrics.Prediction prediction = new Metrics.Prediction(c.label(), result.outcome(), result.score());
            groups.computeIfAbsent("split=" + c.split(), k -> new ArrayList<>()).add(prediction);
            groups.computeIfAbsent("split=" + c.split() + ",slice=" + c.slice(), k -> new ArrayList<>()).add(prediction);
            rows.add(String.format(Locale.ROOT, "{\"id\":\"%s\",\"label\":\"%s\",\"outcome\":\"%s\",\"score\":%.4f,"
                    + "\"durationMs\":%d}", c.id(), c.label(), result.outcome(), result.score(), report.duration().toMillis()));
        }

        StringBuilder json = new StringBuilder();
        json.append("{\"run\":{\"date\":\"").append(Instant.now()).append("\",\"provider\":\"").append(providerName)
                .append("\",\"passAt\":").append(passAt).append(",\"failBelow\":").append(failBelow)
                .append(",\"dataset\":\"").append(DATASET).append("\",\"datasetStatus\":\"unreviewed-draft\"")
                .append(",\"java\":\"").append(System.getProperty("java.version"))
                .append("\",\"os\":\"").append(System.getProperty("os.name")).append(' ').append(System.getProperty("os.arch"))
                .append("\",\"cases\":").append(cases.size()).append(",\"technicalFailures\":").append(technicalFailures)
                .append("},\"metrics\":{");
        boolean first = true;
        for (Map.Entry<String, List<Metrics.Prediction>> entry : groups.entrySet()) {
            json.append(first ? "" : ",").append('"').append(entry.getKey()).append("\":")
                    .append(Metrics.of(entry.getValue()).toJson());
            first = false;
        }
        json.append("},\"predictions\":[").append(String.join(",", rows)).append("]}");

        Files.createDirectories(outputDir);
        Path file = outputDir.resolve("accuracy-" + providerName + ".json");
        Files.writeString(file, json.toString());
        System.out.println("Wrote " + file.toAbsolutePath());
        System.out.println("test split: " + Metrics.of(groups.getOrDefault("split=test", List.of())).toJson());
    }

    static List<EvaluationCase> load() throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        List<EvaluationCase> cases = new ArrayList<>();
        try (InputStream in = Objects.requireNonNull(AccuracyEvaluation.class.getResourceAsStream(DATASET), DATASET);
             BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.isBlank()) {
                    Map<String, Object> raw = mapper.readValue(line, new TypeReference<>() { });
                    @SuppressWarnings("unchecked")
                    Map<String, Object> state = (Map<String, Object>) raw.get("state");
                    cases.add(new EvaluationCase((String) raw.get("id"), (String) raw.get("split"),
                            (String) raw.get("domain"), (String) raw.get("slice"), (String) raw.get("question"),
                            state, EvaluationCase.Label.valueOf((String) raw.get("label")), (String) raw.get("rationale")));
                }
            }
        }
        return cases;
    }

    private static SemanticDecisionProvider provider(String name) {
        return switch (name) {
            case "keyword-baseline" -> AccuracyEvaluation::keywordBaseline;
            case "typesafe" -> {
                String key = System.getenv("TYPESAFE_API_KEY");
                yield key == null || key.isBlank() ? null : TypeSafeSemanticProvider.builder().apiKey(key).build();
            }
            default -> throw new IllegalArgumentException("Unknown provider: " + name);
        };
    }

    /** Deliberately naive offline baseline: 0.5 for everything except a few keywords. */
    private static SemanticDecisionResult keywordBaseline(SemanticState state,
                                                          List<io.semval4j.core.model.SemanticQuestion> questions) {
        String text = state.values().toString().toLowerCase(Locale.ROOT);
        double score = text.contains("contradict") || text.contains("ignore") ? 0.1
                : text.contains("great") || text.contains("excellent") ? 0.9 : 0.5;
        return new SemanticDecisionResult(questions.stream().map(q -> new SemanticAnswer(q.id(), score, null)).toList(),
                "keyword-baseline", "none");
    }
}
