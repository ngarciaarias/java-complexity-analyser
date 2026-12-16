package com.example.analyzer.analysis;

import com.example.analyzer.output.ClassMetrics;
import com.example.analyzer.output.MethodMetrics;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.example.analyzer.analysis.cfg.CFGNode;

/*
 Normalization examples:
 CC = 10, CC_CAP = 20 -> 0.5
 depth = 3, DEPTH_CAP = 6 -> 0.5
 LOC = 50, LOC_CAP = 100 -> 0.5
*/
public class MetricEngine {

    // Hard cap for estimated path count
    private static final long PATH_CAP = 1_000_000L;

    // Caps used to normalize raw metric values
    private static final double CC_CAP = 20.0;
    private static final double DEPTH_CAP = 6.0;
    private static final double LOC_CAP = 100.0;

    // Weights used in the final normalized method score.
    private static final double METHOD_CC_WEIGHT = 0.5;
    private static final double METHOD_DEPTH_WEIGHT = 0.3;
    private static final double METHOD_LOC_WEIGHT = 0.2;

    // the normalized value always stays within [0, 1].
    public double normalize(double value, double cap) {
        if (cap <= 0) {
            throw new IllegalArgumentException("cap must be positive");
        }
        return Math.max(0.0, Math.min(value / cap, 1.0));
    }

    public long estimatePaths(int branches) {
        if (branches <= 0) {
            return 1L;
        }
        if (branches >= 60) {
            return PATH_CAP;
        }

        long paths = 1L << branches;
        return Math.min(paths, PATH_CAP);
    }

    public int computeCC(int edges, int nodes) {
        int cc = edges - nodes + 2;
        return Math.max(cc, 1);
    }

    //Computes CC over the provided nodes
    public int computeCC(List<CFGNode> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return 1;
        }

        int edgeCount = 0;
        for (CFGNode node : nodes) {
            if (node == null || node.getChildren() == null) {
                continue;
            }
            edgeCount += node.getChildren().size();
        }

        return computeCC(edgeCount, nodes.size());
    }

    // Normalize each raw metric first
    public double computeMethodScore(int cc, int depth, int loc) {
        double normCC = normalize(cc, CC_CAP);
        double normDepth = normalize(depth, DEPTH_CAP);
        double normLOC = normalize(loc, LOC_CAP);

        return METHOD_CC_WEIGHT * normCC
                + METHOD_DEPTH_WEIGHT * normDepth
                + METHOD_LOC_WEIGHT * normLOC;
    }

    // Use both max and average to reflect the worst method
    public double computeClassScore(List<MethodMetrics> methods) {
        if (methods == null || methods.isEmpty()) {
            return 0.0;
        }

        double max = methods.stream()
                .mapToDouble(MethodMetrics::score)
                .max()
                .orElse(0.0);

        double avg = methods.stream()
                .mapToDouble(MethodMetrics::score)
                .average()
                .orElse(0.0);

        return 0.6 * max + 0.4 * avg;
    }

    // Weight each class score by how many methods it contains.
    public double computeOverallScore(List<ClassMetrics> classes) {
        if (classes == null || classes.isEmpty()) {
            return 0.0;
        }

        double weightedSum = 0.0;
        int totalMethods = 0;

        for (ClassMetrics cls : classes) {
            if (cls == null || cls.methods() == null) {
                continue;
            }

            int methodCount = cls.methods().size();
            weightedSum += cls.classScore() * methodCount;
            totalMethods += methodCount;
        }

        if (totalMethods == 0) {
            return 0.0;
        }

        return weightedSum / totalMethods;
    }

    public MethodMetrics buildMethodMetrics(
            String methodName,
            int loc,
            int loops,
            int branches,
            int depth,
            int edges,
            int nodes,
            int startLine,
            String filePath
    ) {
        int cc = computeCC(edges, nodes);
        long paths = estimatePaths(branches);
        double score = computeMethodScore(cc, depth, loc);

        return new MethodMetrics(
                methodName,
                loc,
                loops,
                branches,
                depth,
                cc,
                paths,
                score,
                startLine,
                filePath
        );
    }

    //Counts only edges where both endpoints are inside the provided subgraph.
    public int countInternalEdges(List<CFGNode> nodes) {
        if (nodes == null || nodes.isEmpty()) {
            return 0;
        }

        Set<CFGNode> nodeSet = new HashSet<>(nodes);
        int edgeCount = 0;

        for (CFGNode node : nodes) {
            if (node == null || node.getChildren() == null) {
                continue;
            }

            for (CFGNode child : node.getChildren()) {
                if (nodeSet.contains(child)) {
                    edgeCount++;
                }
            }
        }

        return edgeCount;
    }

    // Internal edges should contribute to CC.
    public int computeSubgraphComplexity(DTNode node) {
        if (node == null) {
            return 0;
        }

        List<CFGNode> subgraphNodes = node.getSubgraphNodes();
        int internalEdges = countInternalEdges(subgraphNodes);
        return computeCC(internalEdges, subgraphNodes.size());
    }

    public double computeSubgraphScore(DTNode node) {
        if (node == null) {
            return 0.0;
        }

        List<CFGNode> subgraphNodes = node.getSubgraphNodes();
        int cc = computeSubgraphComplexity(node);

        int maxDepth = 0;
        int loc = 0;

        for (CFGNode cfgNode : subgraphNodes) {
            if (cfgNode == null) {
                continue;
            }

            maxDepth = Math.max(maxDepth, cfgNode.getNestingDepth());

            if (cfgNode.getStatements() != null) {
                loc += cfgNode.getStatements().size();
            }
        }

        return computeMethodScore(cc, maxDepth, loc);
    }

    //Ratio of candidate subgraph CC to parent method CC.
    public double computeReductionRatio(DTNode candidate, int parentComplexity) {
        if (candidate == null || parentComplexity <= 0) {
            return 0.0;
        }

        int subgraphCC = computeSubgraphComplexity(candidate);
        return (double) subgraphCC / parentComplexity;
    }
}