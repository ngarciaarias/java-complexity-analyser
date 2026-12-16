package com.example.analyzer.output;

import java.util.List;

public record ClassMetrics(
        String className,
        String filePath,
        List<MethodMetrics> methods,
        double classScore
) {}