package com.example.analyzer.analysis;

import com.example.analyzer.output.HintType;
import com.example.analyzer.output.MethodMetrics;
import com.example.analyzer.output.RefactoringHint;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.example.analyzer.analysis.cfg.CFGNode;

public class ExtractionAnalyzer {

    // Basic threshold
    private static final int LOOP_THRESHOLD = 3;
    private static final int BRANCH_THRESHOLD = 5;
    private static final int DEPTH_THRESHOLD = 4;

    private static final double HIGH_BRANCH_SCORE = 0.80;
    private static final double HIGH_DEPTH_SCORE = 0.75;

    private static final int MIN_SUBGRAPH_CC = 3;
    private static final int MIN_SUBTREE_SIZE = 3;
    private static final double MIN_SUBGRAPH_SCORE = 0.35;
    private static final double MIN_REDUCTION_RATIO = 0.25;

    private final MetricEngine metricEngine;

    public ExtractionAnalyzer() {
        this(new MetricEngine());
    }

    public ExtractionAnalyzer(MetricEngine metricEngine) {
        if (metricEngine == null) {
            throw new IllegalArgumentException("metricEngine cannot be null");
        }
        this.metricEngine = metricEngine;
    }

    //Analyzes a method using only aggregate method-level metrics.
    public List<RefactoringHint> analyze(MethodMetrics metrics) {
        if (metrics == null) {
            return List.of();
        }

        List<RefactoringHint> hints = new ArrayList<>();
        hints.addAll(analyzeSimpleThreshold(metrics));
        hints.addAll(analyzeScoreAware(metrics));
        return deduplicateHints(hints);
    }

    //Analyzes a method metrics and dominator tree
    public List<RefactoringHint> analyze(MethodMetrics metrics, DTNode root) {
        if (metrics == null) {
            return List.of();
        }

        List<RefactoringHint> hints = new ArrayList<>();
        hints.addAll(analyzeSimpleThreshold(metrics));
        hints.addAll(analyzeScoreAware(metrics));

        if (root != null) {
            hints.addAll(analyzeStructural(root, metrics.methodName(), metrics.cyclomaticComplexity()));
        }

        return deduplicateHints(hints);
    }

    //Produces simple rule based hints
    public List<RefactoringHint> analyze(DTNode root, MethodMetrics metrics) {
        return analyze(metrics, root);
    }

    private List<RefactoringHint> analyzeSimpleThreshold(MethodMetrics metrics) {
        List<RefactoringHint> hints = new ArrayList<>();

        int loops = metrics.loops();
        int branches = metrics.branches();
        int depth = metrics.depth();

        if (loops >= LOOP_THRESHOLD) {
            hints.add(new RefactoringHint(
                    metrics.methodName(),
                    HintType.EXTRACT_METHOD,
                    "This method contains multiple loops. Consider extracting repeated or independent loop logic into a separate method.",
                    null,
                    "loops=" + loops
            ));
        }

        if (branches >= BRANCH_THRESHOLD) {
            hints.add(new RefactoringHint(
                    metrics.methodName(),
                    HintType.SIMPLIFY_CONDITIONALS,
                    "This method contains many conditional branches. Consider simplifying conditional logic.",
                    null,
                    "branches=" + branches
            ));
        }

        if (depth >= DEPTH_THRESHOLD) {
            hints.add(new RefactoringHint(
                    metrics.methodName(),
                    HintType.REDUCE_NESTING,
                    "This method has deep nesting. Consider guard clauses or extracting nested logic.",
                    null,
                    "maxNestingDepth=" + depth
            ));
        }

        return hints;
    }

    //Produces stronger hints when a high score is supported
    private List<RefactoringHint> analyzeScoreAware(MethodMetrics metrics) {
        List<RefactoringHint> hints = new ArrayList<>();

        if (metrics.score() >= HIGH_BRANCH_SCORE && metrics.branches() >= 4) {
            hints.add(new RefactoringHint(
                    metrics.methodName(),
                    HintType.SIMPLIFY_CONDITIONALS,
                    "This method has high overall complexity with many conditional branches. Consider breaking down complex conditions.",
                    null,
                    "normalizedScore=" + metrics.score() + ", branches=" + metrics.branches()
            ));
        }

        if (metrics.score() >= HIGH_DEPTH_SCORE && metrics.depth() >= 3) {
            hints.add(new RefactoringHint(
                    metrics.methodName(),
                    HintType.REDUCE_NESTING,
                    "This method has a high overall complexity score and deep nesting. Consider simplifying the control flow.",
                    null,
                    "normalizedScore=" + metrics.score() + ", depth=" + metrics.depth()
            ));
        }

        return hints;
    }

    // analyze the dominator tree and looks for extraction candidates
    private List<RefactoringHint> analyzeStructural(DTNode root, String methodName, int parentMethodCC) {
        List<RefactoringHint> hints = new ArrayList<>();
        walkTree(root, root, methodName, parentMethodCC, hints);
        return hints;
    }

    private void walkTree(DTNode node, DTNode root, String methodName, int parentMethodCC, List<RefactoringHint> hints) {
        if (node == null) {
            return;
        }

        // Do not suggest extracting the entire method body.
        if (node != root && isExtractionCandidate(node, parentMethodCC)) {
            int subgraphCC = metricEngine.computeSubgraphComplexity(node);
            double ratio = metricEngine.computeReductionRatio(node, parentMethodCC);
            double subgraphScore = metricEngine.computeSubgraphScore(node);

            node.setSubgraphComplexity(subgraphCC);

            //DEBUGGING CODE --- TODO: DELETE LATER
            System.out.println(
                    "Structural hint candidate"
                    + " | CFG ID: " + node.getCfgNode().getId()
                    + " | Subtree size: " + node.getSubtreeSize()
                    + " | CFG range: " + node.getCfgNode().getRange()
                    + " | DT range: " + node.getSourceRange()
                );
            hints.add(new RefactoringHint(
                    methodName,
                    HintType.EXTRACT_METHOD,
                    "This dominated subgraph looks like a good extraction candidate. It has a single structural entry and enough internal complexity to justify separation.",
                    node.getSourceRange(),
                    "subtreeSize=" + node.getSubtreeSize()
                            + ", subgraphCC=" + subgraphCC
                            + ", subgraphScore=" + String.format("%.3f", subgraphScore)
                            + ", reductionRatio=" + String.format("%.3f", ratio)
            ));
        }

        for (DTNode child : node.getChildren()) {
            walkTree(child, root, methodName, parentMethodCC, hints);
        }
    }

    //Decides whether a dominated subtree is a good extraction candidate
    private boolean isExtractionCandidate(DTNode node, int parentMethodCC) {
        if (node == null) {
            return false;
        }

        if (node.getSubtreeSize() < MIN_SUBTREE_SIZE) {
            return false;
        }

        if (!hasSingleEntry(node)) {
            return false;
        }

        if (!hasCleanExits(node)) {
            return false;
        }

        int subgraphCC = metricEngine.computeSubgraphComplexity(node);
        node.setSubgraphComplexity(subgraphCC);

        if (subgraphCC < MIN_SUBGRAPH_CC) {
            return false;
        }

        double subgraphScore = metricEngine.computeSubgraphScore(node);
        if (subgraphScore < MIN_SUBGRAPH_SCORE) {
            return false;
        }

        double reductionRatio = metricEngine.computeReductionRatio(node, parentMethodCC);
        return reductionRatio >= MIN_REDUCTION_RATIO;
    }

    // A valid candidate should have exactly one external predecessor source
    private boolean hasSingleEntry(DTNode node) {
        List<CFGNode> subgraph = node.getSubgraphNodes();
        Set<CFGNode> subgraphSet = new HashSet<>(subgraph);

        Set<CFGNode> externalPredecessors = new HashSet<>();
        CFGNode expectedEntry = node.getCfgNode();

        for (CFGNode cfgNode : subgraph) {
            List<CFGNode> parents = cfgNode.getParents();
            if (parents == null) {
                continue;
            }

            for (CFGNode parent : parents) {
                if (!subgraphSet.contains(parent)) {
                    if (!cfgNode.equals(expectedEntry)) {
                        return false;
                    }
                    externalPredecessors.add(parent);
                }
            }
        }

        return externalPredecessors.size() == 1;
    }

    //Allows one logical exit target outside the subgraph.
    private boolean hasCleanExits(DTNode node) {
        List<CFGNode> subgraph = node.getSubgraphNodes();
        Set<CFGNode> subgraphSet = new HashSet<>(subgraph);

        Set<CFGNode> externalExitTargets = new HashSet<>();

        for (CFGNode cfgNode : subgraph) {
            List<CFGNode> children = cfgNode.getChildren();
            if (children == null) {
                continue;
            }

            for (CFGNode child : children) {
                if (!subgraphSet.contains(child)) {
                    externalExitTargets.add(child);
                }
            }
        }

        return externalExitTargets.size() <= 1;
    }

    private List<RefactoringHint> deduplicateHints(List<RefactoringHint> hints) {
        List<RefactoringHint> result = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();

        for (RefactoringHint hint : hints) {
            String rangeKey = hint.sourceRange() == null ? "no-range" : hint.sourceRange().toString();
            String key = hint.methodName() + "::" + hint.hintType() + "::" + rangeKey;

            if (seen.add(key)) {
                result.add(hint);
            }
        }

        return result;
    }
}