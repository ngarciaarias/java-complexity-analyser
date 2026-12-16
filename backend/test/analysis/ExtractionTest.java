package analysis;

import analysis.cfg.CFGNode;
import org.junit.jupiter.api.Test;
import output.HintType;
import output.MethodMetrics;
import output.RefactoringHint;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ExtractionTest {

    private void connect(CFGNode from, CFGNode to) {
        from.getChildren().add(to);
        to.getParents().add(from);
    }

    private MethodMetrics metrics(
            String name,
            int loc,
            int loops,
            int branches,
            int depth,
            int cc,
            long paths,
            double score
    ) {
        return new MethodMetrics(name, loc, loops, branches, depth, cc, paths, score);
    }

    @Test
    void analyzeShouldReturnNoHintsForLowComplexityMethod() {
        ExtractionAnalyzer analyzer = new ExtractionAnalyzer();

        MethodMetrics m = metrics("simple", 10, 0, 1, 1, 1, 2, 0.10);
        List<RefactoringHint> hints = analyzer.analyze(m);

        assertTrue(hints.isEmpty());
    }

    @Test
    void analyzeShouldReturnLoopBranchAndDepthHintsWhenThresholdExceeded() {
        ExtractionAnalyzer analyzer = new ExtractionAnalyzer();

        MethodMetrics m = metrics("complex", 80, 3, 5, 4, 6, 32, 0.60);
        List<RefactoringHint> hints = analyzer.analyze(m);

        assertTrue(hints.stream().anyMatch(h -> h.hintType() == HintType.EXTRACT_METHOD));
        assertTrue(hints.stream().anyMatch(h -> h.hintType() == HintType.SIMPLIFY_CONDITIONALS));
        assertTrue(hints.stream().anyMatch(h -> h.hintType() == HintType.REDUCE_NESTING));
    }

    @Test
    void analyzeShouldReturnScoreAwareHints() {
        ExtractionAnalyzer analyzer = new ExtractionAnalyzer();

        MethodMetrics m = metrics("scoreHeavy", 90, 1, 4, 3, 8, 16, 0.85);
        List<RefactoringHint> hints = analyzer.analyze(m);

        assertTrue(hints.stream().anyMatch(h ->
                h.hintType() == HintType.SIMPLIFY_CONDITIONALS
        ));

        assertTrue(hints.stream().anyMatch(h ->
                h.hintType() == HintType.REDUCE_NESTING
        ));
    }

    @Test
    void analyzeWithStructureShouldSkipRootAsExtractionCandidate() {
        ExtractionAnalyzer analyzer = new ExtractionAnalyzer();

        CFGNode entry = new CFGNode(0, 0);
        CFGNode a = new CFGNode(1, 1);
        CFGNode b = new CFGNode(2, 1);

        connect(entry, a);
        connect(a, b);

        DTNode root = new DTNode(entry);
        DTNode child = new DTNode(a);
        DTNode grandChild = new DTNode(b);

        root.addChild(child);
        child.addChild(grandChild);

        MethodMetrics m = metrics("methodA", 50, 0, 5, 4, 8, 32, 0.85);
        List<RefactoringHint> hints = analyzer.analyze(m, root);

        // Root itself should not be suggested as an extraction candidate.
        assertTrue(hints.stream().noneMatch(h ->
                h.sourceRange() != null && h.methodName().equals("methodA") && h.hintType() == HintType.EXTRACT_METHOD
                        && root.getSourceRange() != null
                        && h.sourceRange().equals(root.getSourceRange())
        ));
    }

    @Test
    void analyzeShouldDeduplicateRepeatedHints() {
        ExtractionAnalyzer analyzer = new ExtractionAnalyzer();

        MethodMetrics m = metrics("dup", 100, 3, 5, 4, 8, 64, 0.90);
        List<RefactoringHint> hints = analyzer.analyze(m);

        long extractCount = hints.stream()
                .filter(h -> h.hintType() == HintType.EXTRACT_METHOD)
                .count();

        // Depending on structural input there may be more later,
        // but plain metric-only analysis should not duplicate the same hint.
        assertEquals(1, extractCount);
    }

    @Test
    void structuralAnalysisShouldNotSuggestExtractionWhenSubtreeTooSmall() {
        ExtractionAnalyzer analyzer = new ExtractionAnalyzer();

        CFGNode entry = new CFGNode(0, 0);
        CFGNode childCfg = new CFGNode(1, 1);

        connect(entry, childCfg);

        DTNode root = new DTNode(entry);
        DTNode child = new DTNode(childCfg);
        root.addChild(child);

        MethodMetrics m = metrics("small", 50, 0, 2, 2, 8, 8, 0.7);

        List<RefactoringHint> hints = analyzer.analyze(m, root);

        assertTrue(hints.stream().noneMatch(h ->
                h.hintType() == HintType.EXTRACT_METHOD && h.sourceRange() != null
        ));
    }

    @Test
    void structuralAnalysisShouldFailWhenSubgraphHasMultipleExternalEntries() {
        ExtractionAnalyzer analyzer = new ExtractionAnalyzer();

        CFGNode entry = new CFGNode(0, 0);
        CFGNode altEntry = new CFGNode(1, 0);
        CFGNode candidateRootCfg = new CFGNode(2, 1);
        CFGNode inside = new CFGNode(3, 2);

        connect(entry, candidateRootCfg);
        connect(altEntry, candidateRootCfg); // second external predecessor
        connect(candidateRootCfg, inside);

        DTNode root = new DTNode(entry);
        DTNode candidate = new DTNode(candidateRootCfg);
        DTNode child = new DTNode(inside);

        root.addChild(candidate);
        candidate.addChild(child);

        MethodMetrics m = metrics("multiEntry", 70, 0, 5, 4, 10, 16, 0.85);

        List<RefactoringHint> hints = analyzer.analyze(m, root);

        assertTrue(hints.stream().noneMatch(h ->
                h.hintType() == HintType.EXTRACT_METHOD && h.sourceRange() != null
        ));
    }

    @Test
    void structuralAnalysisShouldFailWhenSubgraphHasMultipleExitTargets() {
        ExtractionAnalyzer analyzer = new ExtractionAnalyzer();

        CFGNode entry = new CFGNode(0, 0);
        CFGNode candidateRootCfg = new CFGNode(1, 1);
        CFGNode inside = new CFGNode(2, 2);
        CFGNode outsideA = new CFGNode(3, 0);
        CFGNode outsideB = new CFGNode(4, 0);

        connect(entry, candidateRootCfg);
        connect(candidateRootCfg, inside);
        connect(inside, outsideA);
        connect(candidateRootCfg, outsideB); // two distinct exit targets

        DTNode root = new DTNode(entry);
        DTNode candidate = new DTNode(candidateRootCfg);
        DTNode child = new DTNode(inside);

        root.addChild(candidate);
        candidate.addChild(child);

        MethodMetrics m = metrics("multiExit", 70, 0, 5, 4, 10, 16, 0.85);

        List<RefactoringHint> hints = analyzer.analyze(m, root);

        assertTrue(hints.stream().noneMatch(h ->
                h.hintType() == HintType.EXTRACT_METHOD && h.sourceRange() != null
        ));
    }

    @Test
    void structuralAnalysisShouldFailWhenReductionRatioIsTooSmall() {
        ExtractionAnalyzer analyzer = new ExtractionAnalyzer();

        CFGNode entry = new CFGNode(0, 0);
        CFGNode candidateRootCfg = new CFGNode(1, 1);
        CFGNode inside = new CFGNode(2, 2);
        CFGNode outside = new CFGNode(3, 0);

        connect(entry, candidateRootCfg);
        connect(candidateRootCfg, inside);
        connect(inside, outside);

        DTNode root = new DTNode(entry);
        DTNode candidate = new DTNode(candidateRootCfg);
        DTNode child = new DTNode(inside);

        root.addChild(candidate);
        candidate.addChild(child);

        // parent CC is intentionally very large, so subgraphCC / parentCC stays below threshold
        MethodMetrics m = metrics("lowRatio", 100, 0, 6, 4, 100, 64, 0.9);

        List<RefactoringHint> hints = analyzer.analyze(m, root);

        assertTrue(hints.stream().noneMatch(h ->
                h.hintType() == HintType.EXTRACT_METHOD && h.sourceRange() != null
        ));
    }
}