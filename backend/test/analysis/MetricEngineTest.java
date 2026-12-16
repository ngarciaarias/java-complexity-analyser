package analysis;

import analysis.cfg.CFGNode;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class MetricEngineTest {

    private void connect(CFGNode from, CFGNode to) {
        if (from == null || to == null) {
            return;
        }

        if (!from.getChildren().contains(to)) {
            from.getChildren().add(to);
        }

        if (!to.getParents().contains(from)) {
            to.getParents().add(from);
        }
    }

    @Test
    void normalizeShouldClampBetweenZeroAndOne() {
        MetricEngine engine = new MetricEngine();

        assertEquals(0.5, engine.normalize(10, 20), 1e-9);
        assertEquals(0.0, engine.normalize(-5, 20), 1e-9);
        assertEquals(1.0, engine.normalize(30, 20), 1e-9);
    }

    @Test
    void normalizeShouldRejectNonPositiveCap() {
        MetricEngine engine = new MetricEngine();
        assertThrows(IllegalArgumentException.class, () -> engine.normalize(10, 0));
    }

    @Test
    void estimatePathsShouldReturnOneForZeroOrNegativeBranches() {
        MetricEngine engine = new MetricEngine();

        assertEquals(1L, engine.estimatePaths(0));
        assertEquals(1L, engine.estimatePaths(-3));
    }

    @Test
    void estimatePathsShouldComputePowerOfTwoWithCap() {
        MetricEngine engine = new MetricEngine();

        assertEquals(2L, engine.estimatePaths(1));
        assertEquals(8L, engine.estimatePaths(3));
        assertEquals(1_000_000L, engine.estimatePaths(60));
    }

    @Test
    void computeCCFromEdgesAndNodesShouldHaveMinimumOne() {
        MetricEngine engine = new MetricEngine();

        assertEquals(2, engine.computeCC(0, 0));
        assertEquals(1, engine.computeCC(1, 5));
        assertEquals(3, engine.computeCC(5, 4));
        assertEquals(1, engine.computeCC(0, 3));
    }

    @Test
    void computeCCFromCfgShouldCountAllOutgoingEdges() {
        MetricEngine engine = new MetricEngine();

        CFGNode a = new CFGNode(0, 0);
        CFGNode b = new CFGNode(1, 1);
        CFGNode c = new CFGNode(2, 1);

        connect(a, b);
        connect(a, c);

        // edges = 2, nodes = 3 => CC = 2 - 3 + 2 = 1
        assertEquals(1, engine.computeCC(List.of(a, b, c)));
    }

    @Test
    void countInternalEdgesShouldIgnoreEdgesLeavingSubgraph() {
        MetricEngine engine = new MetricEngine();

        CFGNode a = new CFGNode(0, 0);
        CFGNode b = new CFGNode(1, 1);
        CFGNode outside = new CFGNode(2, 0);

        connect(a, b);
        connect(b, outside);

        assertEquals(1, engine.countInternalEdges(List.of(a, b)));
    }

    @Test
    void computeSubgraphComplexityShouldUseOnlyInternalEdges() {
        MetricEngine engine = new MetricEngine();

        CFGNode a = new CFGNode(0, 0);
        CFGNode b = new CFGNode(1, 1);
        CFGNode outside = new CFGNode(2, 0);

        connect(a, b);
        connect(b, outside);

        DTNode dtRoot = new DTNode(a);
        DTNode dtChild = new DTNode(b);
        dtRoot.addChild(dtChild);

        // internal edges = 1, nodes = 2 => CC = 1 - 2 + 2 = 1
        assertEquals(1, engine.computeSubgraphComplexity(dtRoot));
    }

    @Test
    void computeMethodScoreShouldReturnWeightedNormalizedScore() {
        MetricEngine engine = new MetricEngine();

        double score = engine.computeMethodScore(10, 3, 50);
        // 0.5*(10/20) + 0.3*(3/6) + 0.2*(50/100)
        // = 0.25 + 0.15 + 0.10 = 0.50
        assertEquals(0.5, score, 1e-9);
    }

    @Test
    void computeReductionRatioShouldReturnZeroForBadInput() {
        MetricEngine engine = new MetricEngine();

        assertEquals(0.0, engine.computeReductionRatio(null, 10), 1e-9);
        assertEquals(0.0, engine.computeReductionRatio(new DTNode(new CFGNode(0, 0)), 0), 1e-9);
    }
    @Test
    void computeSubgraphScoreShouldReturnZeroForNullNode() {
        MetricEngine engine = new MetricEngine();
        assertEquals(0.0, engine.computeSubgraphScore(null), 1e-9);
    }

    @Test
    void computeSubgraphScoreShouldUseSubgraphCCMaxDepthAndLoc() {
        MetricEngine engine = new MetricEngine();

        CFGNode rootCfg = new CFGNode(0, 1);
        CFGNode childCfg = new CFGNode(1, 4);

        // One internal edge => CC = 1 - 2 + 2 = 1
        connect(rootCfg, childCfg);

        // loc = 3 total statements
        rootCfg.getStatements().add(com.github.javaparser.StaticJavaParser.parseStatement("a++;"));
        rootCfg.getStatements().add(com.github.javaparser.StaticJavaParser.parseStatement("b++;"));
        childCfg.getStatements().add(com.github.javaparser.StaticJavaParser.parseStatement("c++;"));

        DTNode root = new DTNode(rootCfg);
        root.addChild(new DTNode(childCfg));

        double actual = engine.computeSubgraphScore(root);

        int expectedCC = 1;
        int expectedDepth = 4;
        int expectedLoc = 3;

        double expected = engine.computeMethodScore(expectedCC, expectedDepth, expectedLoc);

        assertEquals(expected, actual, 1e-9);
    }

    @Test
    void computeReductionRatioShouldReturnExactSubgraphToParentRatio() {
        MetricEngine engine = new MetricEngine();

        CFGNode rootCfg = new CFGNode(0, 1);
        CFGNode a = new CFGNode(1, 1);
        CFGNode b = new CFGNode(2, 1);

        // 3 nodes, 4 internal edges => CC = 4 - 3 + 2 = 3
        connect(rootCfg, a);
        connect(rootCfg, b);
        connect(a, b);
        connect(b, a);

        DTNode root = new DTNode(rootCfg);
        root.addChild(new DTNode(a));
        root.addChild(new DTNode(b));

        double ratio = engine.computeReductionRatio(root, 12);

        assertEquals(3.0 / 12.0, ratio, 1e-9);
    }
}