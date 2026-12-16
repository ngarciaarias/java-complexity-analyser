package com.example.analyzer.output;

import java.util.List;

/*
per-class metrics
all refactoring hints
overall codebase-level complexity score.
 */
public record Report(
        List<ClassMetrics> classes,
        List<RefactoringHint> hints,
        double overallScore
) {
    // Returns the classMetrics for a given class name, null -> not found.
     
    public ClassMetrics findClass(String className) {
        return classes.stream()
                .filter(c -> c.className().equals(className))
                .findFirst()
                .orElse(null);
    }
    // hints for a specific method across all classes.
    public List<RefactoringHint> hintsForMethod(String methodName) {
        return hints.stream()
                .filter(h -> h.methodName().equals(methodName))
                .toList();
    }

    //hints for a specific hint type.
    public List<RefactoringHint> hintsOfType(HintType type) {
        return hints.stream()
                .filter(h -> h.hintType() == type)
                .toList();
    }

    //total number of methods analyzed across all classes
    public int totalMethods() {
        return classes.stream()
                .mapToInt(c -> c.methods().size())
                .sum();
    }

    //ClassMetrics list sorted most complex first
    public List<ClassMetrics> classesByComplexity() {
        return classes.stream()
                .sorted((a, b) -> Double.compare(b.classScore(), a.classScore()))
                .toList();
    }
}
