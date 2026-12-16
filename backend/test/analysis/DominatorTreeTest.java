package analysis;

import analysis.cfg.CFGNode;
import org.junit.jupiter.api.Test;
import output.ClassMetrics;
import output.MethodMetrics;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

public class DominatorTreeTest {

    private void connect(CFGNode from, CFGNode to) {
        from.getChildren().add(to);
        to.getParents().add(from);
    }

    @Test
    void constructorShouldRejectNullOrEmptyCfg() {
        assertThrows(IllegalArgumentException.class, () -> new DominatorTree(null));
        assertThrows(IllegalArgumentException.class, () -> new DominatorTree(java.util.List.of()));
    }

    @Test
    void shouldFindEntryNodeAndBuildSimpleLinearTree() {
        CFGNode entry = new CFGNode(0, 0);
        CFGNode n1 = new CFGNode(1, 1);
        CFGNode n2 = new CFGNode(2, 1);

        connect(entry, n1);
        connect(n1, n2);

        DominatorTree tree = new DominatorTree(java.util.List.of(entry, n1, n2));
        tree.build();

        assertTrue(tree.isBuilt());
        assertSame(entry, tree.getEntry());
        assertNotNull(tree.getRoot());
        assertSame(entry, tree.getRoot().getCfgNode());

        assertNull(tree.getImmediateDominators().get(entry));
        assertSame(entry, tree.getImmediateDominators().get(n1));
        assertSame(n1, tree.getImmediateDominators().get(n2));
    }

    @Test
    void domSetsShouldBeCorrectForDiamondShape() {
        CFGNode entry = new CFGNode(0, 0);
        CFGNode left = new CFGNode(1, 1);
        CFGNode right = new CFGNode(2, 1);
        CFGNode join = new CFGNode(3, 0);

        connect(entry, left);
        connect(entry, right);
        connect(left, join);
        connect(right, join);

        DominatorTree tree = new DominatorTree(java.util.List.of(entry, left, right, join));
        tree.build();

        assertEquals(Set.of(entry), tree.getDomSets().get(entry));
        assertEquals(Set.of(entry, left), tree.getDomSets().get(left));
        assertEquals(Set.of(entry, right), tree.getDomSets().get(right));
        assertEquals(Set.of(entry, join), tree.getDomSets().get(join));

        assertSame(entry, tree.getImmediateDominators().get(left));
        assertSame(entry, tree.getImmediateDominators().get(right));
        assertSame(entry, tree.getImmediateDominators().get(join));
    }

    @Test
    void buildShouldCreateTreeStructureFromImmediateDominators() {
        CFGNode entry = new CFGNode(0, 0);
        CFGNode a = new CFGNode(1, 1);
        CFGNode b = new CFGNode(2, 2);

        connect(entry, a);
        connect(a, b);

        DominatorTree tree = new DominatorTree(java.util.List.of(entry, a, b));
        tree.build();

        DTNode root = tree.getRoot();
        assertEquals(1, root.getChildren().size());
        assertEquals(a, root.getChildren()  .get(0).getCfgNode());
        assertEquals(1, root.getChildren().get(0).getChildren().size());
        assertEquals(b, root.getChildren().get(0).getChildren().get(0).getCfgNode());
    }

    @Test
    void getDTNodeShouldReturnMappedTreeNodeAfterBuild() {
        CFGNode entry = new CFGNode(0, 0);
        CFGNode n1 = new CFGNode(1, 1);

        connect(entry, n1);

        DominatorTree tree = new DominatorTree(java.util.List.of(entry, n1));
        tree.build();

        assertNotNull(tree.getDTNode(entry));
        assertNotNull(tree.getDTNode(n1));
        assertEquals(entry, tree.getDTNode(entry).getCfgNode());
        assertEquals(n1, tree.getDTNode(n1).getCfgNode());
    }

    @Test
    void buildTwiceShouldRemainStable() {
        CFGNode entry = new CFGNode(0, 0);
        CFGNode n1 = new CFGNode(1, 1);
        CFGNode n2 = new CFGNode(2, 2);

        connect(entry, n1);
        connect(n1, n2);

        DominatorTree tree = new DominatorTree(java.util.List.of(entry, n1, n2));

        tree.build();
        CFGNode firstIdom = tree.getImmediateDominators().get(n2);

        tree.build();
        CFGNode secondIdom = tree.getImmediateDominators().get(n2);

        assertSame(firstIdom, secondIdom);
        assertSame(n1, secondIdom);
    }

    @Test
    void entryShouldPreferNodeWithoutParentsAndWithChildren() {
        CFGNode isolated = new CFGNode(99, 0);
        CFGNode entry = new CFGNode(0, 0);
        CFGNode n1 = new CFGNode(1, 1);

        connect(entry, n1);

        DominatorTree tree = new DominatorTree(java.util.List.of(isolated, entry, n1));

        assertSame(entry, tree.getEntry());
    }


    @Test
    void buildMethodMetricsShouldPopulateAllFieldsCorrectly() {
        MetricEngine engine = new MetricEngine();

        MethodMetrics m = engine.buildMethodMetrics(
                "foo",
                50,
                2,
                3,
                4,
                10,
                9
        );

        assertEquals("foo", m.methodName());
        assertEquals(50, m.loc());
        assertEquals(2, m.loops());
        assertEquals(3, m.branches());
        assertEquals(4, m.depth());
        assertEquals(3, m.cyclomaticComplexity()); // 10 - 9 + 2
        assertEquals(8L, m.paths());      // 2^3
        assertEquals(engine.computeMethodScore(3, 4, 50), m.score(), 1e-9);
    }

    @Test
    void computeClassScoreShouldUseWeightedMaxAndAverage() {
        MetricEngine engine = new MetricEngine();

        List<MethodMetrics> methods = List.of(
                method("m1", 0.2),
                method("m2", 0.6),
                method("m3", 0.8)
        );

        double score = engine.computeClassScore(methods);

        double expectedMax = 0.8;
        double expectedAvg = (0.2 + 0.6 + 0.8) / 3.0;
        double expected = 0.6 * expectedMax + 0.4 * expectedAvg;

        assertEquals(expected, score, 1e-9);
    }

    @Test
    void computeClassScoreShouldReturnZeroForEmptyList() {
        MetricEngine engine = new MetricEngine();
        assertEquals(0.0, engine.computeClassScore(List.of()), 1e-9);
    }

    @Test
    void computeOverallScoreShouldUseMethodCountWeightedAverage() {
        MetricEngine engine = new MetricEngine();

        ClassMetrics a = new ClassMetrics(
                "A",
                "A.java",
                List.of(method("a1", 0.1)),
                0.2
        );

        ClassMetrics b = new ClassMetrics(
                "B",
                "B.java",
                List.of(method("b1", 0.5), method("b2", 0.7), method("b3", 0.9)),
                0.8
        );

        // weighted = (0.2*1 + 0.8*3) / 4 = 0.65
        double overall = engine.computeOverallScore(List.of(a, b));

        assertEquals(0.65, overall, 1e-9);
    }

    @Test
    void computeOverallScoreShouldReturnZeroForEmptyInput() {
        MetricEngine engine = new MetricEngine();
        assertEquals(0.0, engine.computeOverallScore(List.of()), 1e-9);
    }

    private MethodMetrics method(String name, double score) {
        return new MethodMetrics(name, 10, 0, 1, 1, 1, 2, score);
    }
}