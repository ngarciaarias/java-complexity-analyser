package com.example.analyzer.output;

public record MethodMetrics(
        String methodName,
        int loc,
        int loops,
        int branches,
        int depth,
        int cyclomaticComplexity,
        long paths,
        double score,
        int startLine,
        String filePath
) {
    public MethodMetrics method() {
        return new MethodMetrics(methodName, loc, loops, branches, depth, cyclomaticComplexity, paths, score, startLine, filePath);
    }
}