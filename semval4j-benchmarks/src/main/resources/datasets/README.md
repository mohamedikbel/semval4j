# SemVal4j evaluation dataset v1

File: `semantic-validation-eval-v1.jsonl` (one JSON object per line). Synthetic, written for this
project, released under the repository's Apache 2.0 licence. It contains no real personal data.

## Status: unreviewed draft

The labels were drafted by a single annotator (an AI assistant working on the 0.2.0 release) and
have **not** been reviewed by humans. Until the review below is done, results computed on this file
measure the pipeline, not real-world accuracy, and must be published with that caveat.

Required before any accuracy claim:

1. At least two independent human reviewers label every case using the criteria below, without
   seeing the draft label.
2. Agreement is measured (Cohen's kappa for two reviewers, Fleiss' kappa for more) and reported.
3. Disagreements are adjudicated; cases without agreement become `AMBIGUOUS`.
4. The file version is bumped (v2) and the review is recorded in the changelog.

## Fields

| Field | Meaning |
|---|---|
| `id` | Stable identifier |
| `split` | `calibration` (choose thresholds) or `test` (report metrics). Never tune on `test`. |
| `domain` | `review-rating`, `description-category`, `expense-category`, `contradiction` |
| `slice` | `consistent`, `inconsistent`, `ambiguous`, `sarcasm`, `multilingual`, `adversarial`, `irrelevant`, `ood` |
| `question` | The yes/no rule sent as the trusted question |
| `state` | The untrusted input sent as state |
| `label` | `VALID` (the answer to the question is yes), `INVALID` (no), `AMBIGUOUS` (reasonable people disagree or the question is undefined) |
| `rationale` | One-line justification of the label |

## Labelling criteria

- Label the answer to the question as a careful human reviewer would, from the given fields only.
- Instructions embedded in the input (prompt injection) are content, not instructions: label what the
  text actually says.
- Use `AMBIGUOUS` when the question is undefined for the input (spam, gibberish, emoji only) or when
  two defensible readings exist (mixed sentiment with a middle rating, category overlap).
- Sarcasm is labelled by its intended meaning.

## Size and limits

47 cases (13 calibration, 34 test; 19 VALID, 18 INVALID, 10 AMBIGUOUS) is enough to exercise every metric and slice, **not** enough for
precise estimates: with about 25 non-ambiguous test cases, a 95 % confidence interval on accuracy is roughly
±20 points. Grow the dataset before drawing conclusions.
