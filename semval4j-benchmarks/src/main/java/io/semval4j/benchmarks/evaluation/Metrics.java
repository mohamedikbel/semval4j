package io.semval4j.benchmarks.evaluation;

import io.semval4j.core.model.DecisionOutcome;

import java.util.List;
import java.util.Locale;

/**
 * Classification metrics for a three-way decision (accept / reject / abstain) against binary labels.
 * Positive class = INVALID (the input should be rejected). AMBIGUOUS cases are excluded from the
 * binary metrics and only counted in {@link #ambiguousUncertainRate()}.
 *
 * <ul>
 *   <li>coverage = decided / non-ambiguous</li>
 *   <li>accuracy = correct / decided (accuracy on the cases the system decided)</li>
 *   <li>precision, recall, F1 for rejection, computed on decided cases</li>
 *   <li>false acceptance rate = INVALID accepted / all INVALID</li>
 *   <li>false rejection rate = VALID rejected / all VALID</li>
 *   <li>uncertainty rate = abstained / non-ambiguous</li>
 *   <li>accuracy among accepted = VALID accepted / accepted</li>
 *   <li>Brier score of the raw provider score against y = 1 for VALID, 0 for INVALID (not a proof of
 *   calibration; reported only for comparison between runs)</li>
 * </ul>
 */
public record Metrics(int total, int ambiguous, int truePositives, int falsePositives, int trueNegatives,
                      int falseNegatives, int abstainedValid, int abstainedInvalid, int ambiguousUncertain,
                      double brierSum, int brierCount) {

    /** One scored prediction. */
    public record Prediction(EvaluationCase.Label label, DecisionOutcome outcome, double score) {
    }

    public static Metrics of(List<Prediction> predictions) {
        int ambiguous = 0, tp = 0, fp = 0, tn = 0, fn = 0, absValid = 0, absInvalid = 0, ambUncertain = 0, brierN = 0;
        double brier = 0;
        for (Prediction p : predictions) {
            if (p.label() == EvaluationCase.Label.AMBIGUOUS) {
                ambiguous++;
                if (p.outcome() == DecisionOutcome.UNCERTAIN) {
                    ambUncertain++;
                }
                continue;
            }
            boolean invalid = p.label() == EvaluationCase.Label.INVALID;
            double y = invalid ? 0.0 : 1.0;
            brier += (p.score() - y) * (p.score() - y);
            brierN++;
            switch (p.outcome()) {
                case INVALID -> {
                    if (invalid) {
                        tp++;
                    } else {
                        fp++;
                    }
                }
                case VALID -> {
                    if (invalid) {
                        fn++;
                    } else {
                        tn++;
                    }
                }
                case UNCERTAIN -> {
                    if (invalid) {
                        absInvalid++;
                    } else {
                        absValid++;
                    }
                }
            }
        }
        return new Metrics(predictions.size(), ambiguous, tp, fp, tn, fn, absValid, absInvalid, ambUncertain, brier, brierN);
    }

    public int nonAmbiguous() {
        return total - ambiguous;
    }

    public int decided() {
        return truePositives + falsePositives + trueNegatives + falseNegatives;
    }

    public double coverage() {
        return ratio(decided(), nonAmbiguous());
    }

    public double accuracy() {
        return ratio(truePositives + trueNegatives, decided());
    }

    public double precision() {
        return ratio(truePositives, truePositives + falsePositives);
    }

    public double recall() {
        return ratio(truePositives, truePositives + falseNegatives);
    }

    public double f1() {
        double p = precision();
        double r = recall();
        return Double.isNaN(p) || Double.isNaN(r) || p + r == 0 ? Double.NaN : 2 * p * r / (p + r);
    }

    public double falseAcceptanceRate() {
        return ratio(falseNegatives, truePositives + falseNegatives + abstainedInvalid);
    }

    public double falseRejectionRate() {
        return ratio(falsePositives, trueNegatives + falsePositives + abstainedValid);
    }

    public double uncertaintyRate() {
        return ratio(abstainedValid + abstainedInvalid, nonAmbiguous());
    }

    public double accuracyAmongAccepted() {
        return ratio(trueNegatives, trueNegatives + falseNegatives);
    }

    public double ambiguousUncertainRate() {
        return ratio(ambiguousUncertain, ambiguous);
    }

    public double brierScore() {
        return ratio(brierSum, brierCount);
    }

    private static double ratio(double numerator, double denominator) {
        return denominator == 0 ? Double.NaN : numerator / denominator;
    }

    /** @return a stable JSON rendering (NaN rendered as null) */
    public String toJson() {
        return String.format(Locale.ROOT, "{\"total\":%d,\"ambiguous\":%d,\"decided\":%d,\"tp\":%d,\"fp\":%d,\"tn\":%d,"
                        + "\"fn\":%d,\"abstained\":%d,\"coverage\":%s,\"accuracy\":%s,\"precision\":%s,\"recall\":%s,"
                        + "\"f1\":%s,\"falseAcceptanceRate\":%s,\"falseRejectionRate\":%s,\"uncertaintyRate\":%s,"
                        + "\"accuracyAmongAccepted\":%s,\"ambiguousUncertainRate\":%s,\"brier\":%s}",
                total, ambiguous, decided(), truePositives, falsePositives, trueNegatives, falseNegatives,
                abstainedValid + abstainedInvalid, num(coverage()), num(accuracy()), num(precision()), num(recall()),
                num(f1()), num(falseAcceptanceRate()), num(falseRejectionRate()), num(uncertaintyRate()),
                num(accuracyAmongAccepted()), num(ambiguousUncertainRate()), num(brierScore()));
    }

    private static String num(double value) {
        return Double.isNaN(value) ? "null" : String.format(Locale.ROOT, "%.4f", value);
    }
}
