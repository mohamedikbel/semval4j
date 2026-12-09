# Human review kit for `semantic-validation-eval-v1`

The draft labels were written by a single AI annotator. Before publishing accuracy figures, at least
two people must label every case **independently** and **without seeing the draft labels**.

1. Each reviewer copies `review-sheet-v1.csv` (it contains no draft label), fills `reviewer_label`
   with `VALID`, `INVALID` or `AMBIGUOUS` following the criteria in `../README.md`, and saves it, for
   example as `alice.csv` and `bob.csv`.
2. Compute agreement, including the comparison with the draft labels:

   ```bash
   java -cp semval4j-benchmarks/target/benchmarks.jar \
        io.semval4j.benchmarks.evaluation.AnnotatorAgreement alice.csv bob.csv
   ```

   It prints the raw agreement, Cohen's kappa for the two reviewers and for each reviewer against the
   draft labels, and the list of disagreements.
3. Adjudicate disagreements together; cases without agreement become `AMBIGUOUS`.
4. Publish the result as `semantic-validation-eval-v2.jsonl`, record kappa and the reviewers' roles
   in the dataset README and the changelog, and rerun `LiveProviderEvaluationTest`.

Interpretation commonly used for kappa: < 0.4 weak, 0.4–0.6 moderate, 0.6–0.8 substantial,
> 0.8 almost perfect. Low agreement means the labelling criteria need work before any accuracy claim.
