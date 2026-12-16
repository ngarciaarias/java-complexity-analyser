package analysis.cfg;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class CFGBuilderTest {

    @Test
    public void testSimpleMethod() {
        String code = "class Test { void m() { int x = 1; x++; } }";
        CFGBuilder.CFGResult result = buildCFG(code);
        // Entry (0) -> int x=1 (1) -> x++ (2) -> Exit (3)
        // Nodes: 4
        // Edges: 3 (0->1, 1->2, 2->3)
        // CC = 3 - 4 + 2 = 1
        assertEquals(4, result.nodeCount(), "Node count mismatch");
        assertEquals(3, result.edgeCount(), "Edge count mismatch");
        assertEquals(1, computeCC(result));
    }

    @Test
    public void testIfElse() {
        String code = "class Test { void m(boolean b) { if (b) { x=1; } else { x=2; } } }";
        CFGBuilder.CFGResult result = buildCFG(code);
        // CC should be 2
        assertEquals(2, computeCC(result));
    }

    @Test
    public void testWhileLoop() {
        String code = "class Test { void m(boolean b) { while (b) { x=1; } } }";
        CFGBuilder.CFGResult result = buildCFG(code);
        // CC should be 2
        assertEquals(2, computeCC(result));
    }

    @Test
    public void testSwitchStmt() {
        String code = "class Test { void m(int x) { switch(x) { case 1: y=1; break; default: y=2; } } }";
        CFGBuilder.CFGResult result = buildCFG(code);
        // switch (1), case 1 (2), default (3)
        // CC should be 3 (1 branch for switch/case 1, 1 for default)
        // Actually switch with 2 entries has 2 branches. CC = 2.
        // Wait, edges - nodes + 2.
        // Entry -> Switch
        // Switch -> Case 1 -> y=1 -> break -> Exit
        // Switch -> Default -> y=2 -> Exit
        assertEquals(2, computeCC(result));
    }

    @Test
    public void testReturnStmt() {
        String code = "class Test { void m(boolean b) { if (b) return; x=1; } }";
        CFGBuilder.CFGResult result = buildCFG(code);
        // if (b) { return; } x=1;
        // Branches: 2
        assertEquals(2, computeCC(result));
    }

    private CFGBuilder.CFGResult buildCFG(String code) {
        CompilationUnit cu = StaticJavaParser.parse(code);
        MethodDeclaration method = cu.findFirst(MethodDeclaration.class).get();
        return CFGBuilder.build(method);
    }

    private int computeCC(CFGBuilder.CFGResult result) {
        return result.edgeCount() - result.nodeCount() + 2;
    }
    @Test
    public void testForLoop() {
        String code = "class Test { void m() { for(int i=0; i<10; i++) { x=i; } } }";
        CFGBuilder.CFGResult result = buildCFG(code);
        // Entry -> int i=0 -> cond (i<10) -> x=i -> update (i++) -> cond
        // cond -> exitLoop -> Exit
        assertTrue(result.nodeCount() > 4);
    }

    @Test
    public void testForEachLoop() {
        String code = "class Test { void m(List<Integer> list) { for(Integer i : list) { x=i; } } }";
        CFGBuilder.CFGResult result = buildCFG(code);
        assertTrue(result.nodeCount() > 3);
    }

    @Test
    public void testDoWhileLoop() {
        String code = "class Test { void m() { do { x=1; } while(true); } }";
        CFGBuilder.CFGResult result = buildCFG(code);
        assertTrue(result.nodeCount() > 3);
    }

    @Test
    public void testBreakContinue() {
        String code = "class Test { void m() { while(true) { if(a) break; if(b) continue; x=1; } } }";
        CFGBuilder.CFGResult result = buildCFG(code);
        // This covers break/continue in processStatement
        assertTrue(result.nodeCount() > 5);
    }

    @Test
    public void testUnreachableCode() {
        String code = "class Test { void m() { return; x=1; } }";
        CFGBuilder.CFGResult result = buildCFG(code);
        // x=1 is unreachable, should be handled by 'if (last == null) break;' in BlockStmt handling
        // Wait, return in BlockStmt:
        // { return; x=1; }
        // last = processStatement(return, Entry) -> null
        // if (last == null) break;
        // returns null.
        assertTrue(result.nodeCount() > 0);
    }

    @Test
    public void testComplexIf() {
        // Test if without else
        String code = "class Test { void m() { if(a) { x=1; } } }";
        CFGBuilder.CFGResult result = buildCFG(code);
        assertTrue(result.nodeCount() > 3);
    }
}
