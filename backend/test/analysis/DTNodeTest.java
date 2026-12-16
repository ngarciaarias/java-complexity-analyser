package analysis;

import analysis.cfg.CFGNode;
import com.github.javaparser.Position;
import com.github.javaparser.Range;
import com.github.javaparser.StaticJavaParser;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class DTNodeTest {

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
    void constructorShouldRejectNullCfgNode() {
        assertThrows(IllegalArgumentException.class, () -> new DTNode(null));
    }

    @Test
    void addChildShouldIgnoreNullSelfAndDuplicate() {
        CFGNode rootCfg = new CFGNode(0, 0);
        CFGNode childCfg = new CFGNode(1, 1);

        DTNode root = new DTNode(rootCfg);
        DTNode child = new DTNode(childCfg);

        root.addChild(null);
        root.addChild(root);
        root.addChild(child);
        root.addChild(child);

        assertEquals(1, root.getChildren().size());
        assertEquals(child, root.getChildren().get(0));
    }

    @Test
    void isLeafShouldReflectChildrenPresence() {
        DTNode root = new DTNode(new CFGNode(0, 0));
        assertTrue(root.isLeaf());

        root.addChild(new DTNode(new CFGNode(1, 1)));
        assertFalse(root.isLeaf());
    }

    @Test
    void getSubgraphNodesShouldCollectEntireSubtree() {
        DTNode root = new DTNode(new CFGNode(0, 0));
        DTNode child1 = new DTNode(new CFGNode(1, 1));
        DTNode child2 = new DTNode(new CFGNode(2, 1));
        DTNode grandChild = new DTNode(new CFGNode(3, 2));

        root.addChild(child1);
        root.addChild(child2);
        child1.addChild(grandChild);

        List<CFGNode> subgraph = root.getSubgraphNodes();

        assertEquals(4, subgraph.size());
        assertTrue(subgraph.contains(root.getCfgNode()));
        assertTrue(subgraph.contains(child1.getCfgNode()));
        assertTrue(subgraph.contains(child2.getCfgNode()));
        assertTrue(subgraph.contains(grandChild.getCfgNode()));
    }

    @Test
    void getSubtreeSizeShouldMatchCollectedSubgraphSize() {
        DTNode root = new DTNode(new CFGNode(0, 0));
        DTNode child1 = new DTNode(new CFGNode(1, 1));
        DTNode child2 = new DTNode(new CFGNode(2, 1));

        root.addChild(child1);
        root.addChild(child2);

        assertEquals(3, root.getSubtreeSize());
        assertEquals(1, child1.getSubtreeSize());
    }

    @Test
    void sourceRangeShouldUseCfgNodeRangeWhenPresent() {
        CFGNode cfg = new CFGNode(0, 0);
        Range range = new Range(new Position(1, 1), new Position(1, 10));
        cfg.setRange(range);

        DTNode node = new DTNode(cfg);

        assertEquals(range, node.getSourceRange());
    }

    @Test
    void setSubgraphComplexityShouldClampToNonNegative() {
        DTNode node = new DTNode(new CFGNode(0, 0));

        node.setSubgraphComplexity(-5);
        assertEquals(0, node.getSubgraphComplexity());

        node.setSubgraphComplexity(7);
        assertEquals(7, node.getSubgraphComplexity());
    }

    @Test
    void buildTwiceShouldRemainStable() {
        CFGNode entry = new CFGNode(0, 0);
        CFGNode n1 = new CFGNode(1, 1);
        connect(entry, n1);

        DominatorTree tree = new DominatorTree(java.util.List.of(entry, n1));
        tree.build();
        var first = tree.getImmediateDominators().get(n1);

        tree.build();
        var second = tree.getImmediateDominators().get(n1);

        assertEquals(first, second);
    }

    @Test
    void getSourceRangeShouldFallbackToFirstStatementRangeWhenCfgRangeIsNull() {
        CFGNode cfg = new CFGNode(0, 0);

        var stmt = StaticJavaParser.parseStatement("int x = 0;");
        cfg.getStatements().add(stmt);

        DTNode node = new DTNode(cfg);

        Range expected = stmt.getRange().orElse(null);
        assertEquals(expected, node.getSourceRange());
    }

    @Test
    void getSourceRangeShouldReturnNullWhenNoCfgRangeAndNoStatements() {
        CFGNode cfg = new CFGNode(0, 0);
        DTNode node = new DTNode(cfg);

        assertNull(node.getSourceRange());
    }
}