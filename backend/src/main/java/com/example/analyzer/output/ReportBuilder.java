package com.example.analyzer.output;

import java.util.ArrayList;
import java.util.List;

/*
builds a final {@link Report}.
How to use:
   ReportBuilder builder = new ReportBuilder(metricEngine);
   builder.addClass(classMetrics);
   builder.addHints(hints);
   Report report = builder.build();
 */
public class ReportBuilder {

    private final List<ClassMetrics> classes = new ArrayList<>();
    private final List<RefactoringHint> hints = new ArrayList<>();

    public interface OverallScoreComputer {
        double compute(List<ClassMetrics> classes);
    }

    private final OverallScoreComputer scoreComputer;

    /**
     * @param scoreComputer strategy to compute the overall codebase score.
     *                      Typically {@code metricEngine::computeOverallScore}.
     */
    public ReportBuilder(OverallScoreComputer scoreComputer) {
        this.scoreComputer = scoreComputer;
    }

    //Adds the metrics for one class to the accumulating report
    public ReportBuilder addClass(ClassMetrics classMetrics) {
        classes.add(classMetrics);
        return this;
    }

    //Adds all methods for a class at once.
    public ReportBuilder addClasses(List<ClassMetrics> classMetrics) {
        classes.addAll(classMetrics);
        return this;
    }

    // Adds a single refactoring hint.
    public ReportBuilder addHint(RefactoringHint hint) {
        hints.add(hint);
        return this;
    }

    // Adds a batch of refactoring hints (e.g. from ExtractionAnalyzer).
    public ReportBuilder addHints(List<RefactoringHint> newHints) {
        hints.addAll(newHints);
        return this;
    }

    public boolean isEmpty() {
        return classes.isEmpty();
    }

    //Can be called multiple times; each call produces a fresh snapshot
    public Report build() {
        double overall = scoreComputer.compute(List.copyOf(classes));
        return new Report(
                List.copyOf(classes),
                List.copyOf(hints),
                overall
        );
    }

    //resets builder to be reused for a new analysis run.
    public ReportBuilder reset() {
        classes.clear();
        hints.clear();
        return this;
    }
}
