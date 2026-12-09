package io.semval4j.benchmarks.evaluation;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Inter-annotator agreement for the dataset review: raw agreement and Cohen's kappa between two
 * reviewers, and between each reviewer and the draft labels.
 *
 * <p>Input: CSV files with a header containing {@code id} and {@code reviewer_label} columns
 * (the review sheet format). Rows with an empty label are ignored.
 */
public final class AnnotatorAgreement {

    private AnnotatorAgreement() {
    }

    /** Agreement statistics for two label maps. */
    public record Agreement(int compared, int agreements, double rawAgreement, double kappa, List<String> disagreements) {
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 2) {
            System.err.println("Usage: AnnotatorAgreement <reviewerA.csv> <reviewerB.csv>");
            System.exit(2);
        }
        Map<String, String> a = readLabels(Path.of(args[0]));
        Map<String, String> b = readLabels(Path.of(args[1]));
        Map<String, String> draft = new LinkedHashMap<>();
        AccuracyEvaluation.load().forEach(c -> draft.put(c.id(), c.label().name()));

        print("reviewer A vs reviewer B", cohen(a, b));
        print("reviewer A vs draft labels", cohen(a, draft));
        print("reviewer B vs draft labels", cohen(b, draft));
    }

    private static void print(String title, Agreement agreement) {
        System.out.printf(Locale.ROOT, "%s: compared=%d agreement=%.3f kappa=%.3f%n", title,
                agreement.compared(), agreement.rawAgreement(), agreement.kappa());
        agreement.disagreements().forEach(d -> System.out.println("  " + d));
    }

    /** Cohen's kappa over the ids labelled in both maps. */
    public static Agreement cohen(Map<String, String> a, Map<String, String> b) {
        Set<String> categories = new TreeSet<>();
        List<String> ids = new ArrayList<>();
        for (String id : a.keySet()) {
            if (b.containsKey(id)) {
                ids.add(id);
                categories.add(a.get(id));
                categories.add(b.get(id));
            }
        }
        int n = ids.size();
        if (n == 0) {
            return new Agreement(0, 0, Double.NaN, Double.NaN, List.of());
        }
        int agree = 0;
        Map<String, Integer> countA = new LinkedHashMap<>();
        Map<String, Integer> countB = new LinkedHashMap<>();
        List<String> disagreements = new ArrayList<>();
        for (String id : ids) {
            String la = a.get(id);
            String lb = b.get(id);
            countA.merge(la, 1, Integer::sum);
            countB.merge(lb, 1, Integer::sum);
            if (la.equals(lb)) {
                agree++;
            } else {
                disagreements.add(id + ": " + la + " vs " + lb);
            }
        }
        double observed = (double) agree / n;
        double expected = 0;
        for (String category : categories) {
            expected += (countA.getOrDefault(category, 0) / (double) n) * (countB.getOrDefault(category, 0) / (double) n);
        }
        double kappa = expected == 1.0 ? 1.0 : (observed - expected) / (1 - expected);
        return new Agreement(n, agree, observed, kappa, disagreements);
    }

    static Map<String, String> readLabels(Path csv) throws IOException {
        List<List<String>> rows = parseCsv(Files.readString(csv, StandardCharsets.UTF_8));
        if (rows.isEmpty()) {
            return Map.of();
        }
        List<String> header = rows.get(0);
        int idColumn = header.indexOf("id");
        int labelColumn = header.indexOf("reviewer_label");
        if (idColumn < 0 || labelColumn < 0) {
            throw new IllegalArgumentException(csv + ": header must contain 'id' and 'reviewer_label'");
        }
        Map<String, String> labels = new LinkedHashMap<>();
        for (List<String> row : rows.subList(1, rows.size())) {
            if (row.size() <= Math.max(idColumn, labelColumn)) {
                continue;
            }
            String label = row.get(labelColumn).trim().toUpperCase(Locale.ROOT);
            if (label.isEmpty()) {
                continue;
            }
            EvaluationCase.Label.valueOf(label);
            labels.put(row.get(idColumn).trim(), label);
        }
        return labels;
    }

    /** Minimal RFC 4180 parser: quoted fields, doubled quotes, commas and newlines inside quotes. */
    static List<List<String>> parseCsv(String text) {
        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < text.length() && text.charAt(i + 1) == '"') {
                    field.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                } else {
                    field.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                row.add(field.toString());
                field.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    i++;
                }
                row.add(field.toString());
                field.setLength(0);
                rows.add(row);
                row = new ArrayList<>();
            } else {
                field.append(c);
            }
        }
        if (field.length() > 0 || !row.isEmpty()) {
            row.add(field.toString());
            rows.add(row);
        }
        return rows;
    }
}
