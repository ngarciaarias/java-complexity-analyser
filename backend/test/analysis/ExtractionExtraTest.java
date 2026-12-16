package analysis;

import analysis.cfg.CFGNode;
import com.github.javaparser.StaticJavaParser;
import org.junit.jupiter.api.Test;
import output.HintType;
import output.MethodMetrics;
import output.RefactoringHint;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ExtractionExtraTest {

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

    private boolean invokeHasSingleEntry(ExtractionAnalyzer analyzer, DTNode node) throws Exception {
        Method method = ExtractionAnalyzer.class.getDeclaredMethod("hasSingleEntry", DTNode.class);
        method.setAccessible(true);
        return (boolean) method.invoke(analyzer, node);
    }

    private boolean invokeHasCleanExits(ExtractionAnalyzer analyzer, DTNode node) throws Exception {
        Method method = ExtractionAnalyzer.class.getDeclaredMethod("hasCleanExits", DTNode.class);
        method.setAccessible(true);
        return (boolean) method.invoke(analyzer, node);
    }

    private boolean invokeIsExtractionCandidate(ExtractionAnalyzer analyzer, DTNode node, int parentMethodCC) throws Exception {
        Method method = ExtractionAnalyzer.class.getDeclaredMethod("isExtractionCandidate", DTNode.class, int.class);
        method.setAccessible(true);
        return (boolean) method.invoke(analyzer, node, parentMethodCC);
    }

    @SuppressWarnings("unchecked")
    private List<RefactoringHint> invokeWalkTree(
            ExtractionAnalyzer analyzer,
            DTNode node,
            DTNode root,
            String methodName,
            int parentMethodCC
    ) throws Exception {
        Method method = ExtractionAnalyzer.class.getDeclaredMethod(
                "walkTree",
                DTNode.class,
                DTNode.class,
                String.class,
                int.class,
                List.class
        );
        method.setAccessible(true);

        List<RefactoringHint> hints = new ArrayList<>();
        method.invoke(analyzer, node, root, methodName, parentMethodCC, hints);
        return hints;
    }

    @Test
    void hasSingleEntryShouldReturnTrueForValidSingleExternalPredecessor() throws Exception {
        ExtractionAnalyzer analyzer = new ExtractionAnalyzer();

        CFGNode entry = new CFGNode(0, 0);
        CFGNode rootCfg = new CFGNode(1, 1);
        CFGNode childA = new CFGNode(2, 2);
        CFGNode childB = new CFGNode(3, 2);

        connect(entry, rootCfg);
        connect(rootCfg, childA);
        connect(rootCfg, childB);

        DTNode node = new DTNode(rootCfg);
        node.addChild(new DTNode(childA));
        node.addChild(new DTNode(childB));

        assertTrue(invokeHasSingleEntry(analyzer, node));
    }

    @Test
    void hasSingleEntryShouldReturnFalseWhenExternalFlowEntersNonRootNode() throws Exception {
        ExtractionAnalyzer analyzer = new ExtractionAnalyzer();

        CFGNode entry = new CFGNode(0, 0);
        CFGNode rootCfg = new CFGNode(1, 1);
        CFGNode childA = new CFGNode(2, 2);
        CFGNode childB = new CFGNode(3, 2);

        connect(entry, rootCfg);
        connect(entry, childA); // invalid extra entry into non-root node
        connect(rootCfg, childA);
        connect(rootCfg, childB);

        DTNode node = new DTNode(rootCfg);
        node.addChild(new DTNode(childA));
        node.addChild(new DTNode(childB));

        assertFalse(invokeHasSingleEntry(analyzer, node));
    }

    @Test
    void hasSingleEntryShouldReturnFalseWhenThereAreTwoExternalPredecessorSources() throws Exception {
        ExtractionAnalyzer analyzer = new ExtractionAnalyzer();

        CFGNode entry1 = new CFGNode(0, 0);
        CFGNode entry2 = new CFGNode(9, 0);
        CFGNode rootCfg = new CFGNode(1, 1);
        CFGNode childA = new CFGNode(2, 2);
        CFGNode childB = new CFGNode(3, 2);

        connect(entry1, rootCfg);
        connect(entry2, rootCfg); // second external predecessor source
        connect(rootCfg, childA);
        connect(rootCfg, childB);

        DTNode node = new DTNode(rootCfg);
        node.addChild(new DTNode(childA));
        node.addChild(new DTNode(childB));

        assertFalse(invokeHasSingleEntry(analyzer, node));
    }

    @Test
    void hasCleanExitsShouldReturnTrueWhenThereIsAtMostOneLogicalExitTarget() throws Exception {
        ExtractionAnalyzer analyzer = new ExtractionAnalyzer();

        CFGNode rootCfg = new CFGNode(1, 1);
        CFGNode childA = new CFGNode(2, 2);
        CFGNode childB = new CFGNode(3, 2);
        CFGNode outside = new CFGNode(4, 0);

        connect(rootCfg, childA);
        connect(rootCfg, childB);
        connect(childA, outside);
        connect(childB, outside); // same outside target is still a clean single exit

        DTNode node = new DTNode(rootCfg);
        node.addChild(new DTNode(childA));
        node.addChild(new DTNode(childB));

        assertTrue(invokeHasCleanExits(analyzer, node));
    }

    @Test
    void hasCleanExitsShouldReturnFalseWhenThereAreTwoDistinctExitTargets() throws Exception {
        ExtractionAnalyzer analyzer = new ExtractionAnalyzer();

        CFGNode rootCfg = new CFGNode(1, 1);
        CFGNode childA = new CFGNode(2, 2);
        CFGNode childB = new CFGNode(3, 2);
        CFGNode outside1 = new CFGNode(4, 0);
        CFGNode outside2 = new CFGNode(5, 0);

        connect(rootCfg, childA);
        connect(rootCfg, childB);
        connect(childA, outside1);
        connect(childB, outside2);

        DTNode node = new DTNode(rootCfg);
        node.addChild(new DTNode(childA));
        node.addChild(new DTNode(childB));

        assertFalse(invokeHasCleanExits(analyzer, node));
    }

    @Test
    void isExtractionCandidateShouldReturnFalseForNullNode() throws Exception {
        ExtractionAnalyzer analyzer = new ExtractionAnalyzer();
        assertFalse(invokeIsExtractionCandidate(analyzer, null, 10));
    }

    @Test
    void isExtractionCandidateShouldReturnFalseWhenSubtreeIsTooSmall() throws Exception {
        ExtractionAnalyzer analyzer = new ExtractionAnalyzer();

        CFGNode rootCfg = new CFGNode(1, 1);
        DTNode node = new DTNode(rootCfg);

        assertFalse(invokeIsExtractionCandidate(analyzer, node, 10));
    }

    @Test
    void isExtractionCandidateShouldReturnFalseWhenReductionRatioIsTooSmall() throws Exception {
        ExtractionAnalyzer analyzer = new ExtractionAnalyzer();

        CFGNode entry = new CFGNode(0, 0);
        CFGNode rootCfg = new CFGNode(1, 6);
        CFGNode a = new CFGNode(2, 6);
        CFGNode b = new CFGNode(3, 6);
        CFGNode outside = new CFGNode(4, 0);

        connect(entry, rootCfg);

        // Dense internal subgraph to make CC high enough
        connect(rootCfg, a);
        connect(rootCfg, b);
        connect(a, rootCfg);
        connect(a, b);
        connect(b, rootCfg);
        connect(b, a);

        connect(b, outside); // one logical exit target

        DTNode node = new DTNode(rootCfg);
        node.addChild(new DTNode(a));
        node.addChild(new DTNode(b));

        assertFalse(invokeIsExtractionCandidate(analyzer, node, 100)); // low ratio: 5 / 100
    }

    @Test
    void isExtractionCandidateShouldReturnTrueForWellFormedHighValueSubgraph() throws Exception {
        ExtractionAnalyzer analyzer = new ExtractionAnalyzer();

        CFGNode entry = new CFGNode(0, 0);
        CFGNode rootCfg = new CFGNode(1, 6);
        CFGNode a = new CFGNode(2, 6);
        CFGNode b = new CFGNode(3, 6);
        CFGNode outside = new CFGNode(4, 0);

        // Give each node one parsed statement so loc is non-zero as well.
        rootCfg.getStatements().add(StaticJavaParser.parseStatement("x++;"));
        a.getStatements().add(StaticJavaParser.parseStatement("y++;"));
        b.getStatements().add(StaticJavaParser.parseStatement("z++;"));

        connect(entry, rootCfg);

        // Complete directed connectivity among subtree nodes (no self loops)
        connect(rootCfg, a);
        connect(rootCfg, b);
        connect(a, rootCfg);
        connect(a, b);
        connect(b, rootCfg);
        connect(b, a);

        connect(b, outside); // one exit target

        DTNode node = new DTNode(rootCfg);
        node.addChild(new DTNode(a));
        node.addChild(new DTNode(b));

        assertTrue(invokeIsExtractionCandidate(analyzer, node, 10));
    }

    @Test
    void walkTreeShouldSkipRootAndAddHintForValidChildCandidate() throws Exception {
        ExtractionAnalyzer analyzer = new ExtractionAnalyzer();

        CFGNode entry = new CFGNode(0, 0);
        CFGNode candidateRootCfg = new CFGNode(1, 6);
        CFGNode a = new CFGNode(2, 6);
        CFGNode b = new CFGNode(3, 6);
        CFGNode outside = new CFGNode(4, 0);

        entry.setRange(new com.github.javaparser.Range(
                new com.github.javaparser.Position(1, 1),
                new com.github.javaparser.Position(1, 5)
        ));
        candidateRootCfg.setRange(new com.github.javaparser.Range(
                new com.github.javaparser.Position(2, 1),
                new com.github.javaparser.Position(2, 10)
        ));

        candidateRootCfg.getStatements().add(StaticJavaParser.parseStatement("x++;"));
        a.getStatements().add(StaticJavaParser.parseStatement("y++;"));
        b.getStatements().add(StaticJavaParser.parseStatement("z++;"));

        connect(entry, candidateRootCfg);
        connect(candidateRootCfg, a);
        connect(candidateRootCfg, b);
        connect(a, candidateRootCfg);
        connect(a, b);
        connect(b, candidateRootCfg);
        connect(b, a);
        connect(b, outside);

        DTNode root = new DTNode(entry);
        DTNode candidate = new DTNode(candidateRootCfg);
        candidate.addChild(new DTNode(a));
        candidate.addChild(new DTNode(b));
        root.addChild(candidate);

        List<RefactoringHint> hints = invokeWalkTree(analyzer, root, root, "demoMethod", 10);

        assertEquals(1, hints.size());

        RefactoringHint hint = hints.get(0);
        assertEquals("demoMethod", hint.methodName());
        assertEquals(HintType.EXTRACT_METHOD, hint.hintType());
        assertEquals(candidate.getSourceRange(), hint.sourceRange());
        assertTrue(hint.triggeringMetric().contains("subtreeSize="));
        assertTrue(hint.triggeringMetric().contains("subgraphCC="));
        assertTrue(hint.triggeringMetric().contains("subgraphScore="));
        assertTrue(hint.triggeringMetric().contains("reductionRatio="));
    }
}