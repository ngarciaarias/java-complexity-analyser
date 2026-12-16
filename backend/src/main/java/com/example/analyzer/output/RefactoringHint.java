package com.example.analyzer.output;

import com.github.javaparser.Range;

public record RefactoringHint(
        String methodName,
        HintType hintType,
        String message,
        Range sourceRange,
        String triggeringMetric
) {}