package analysis;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.MethodDeclaration;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class AnalysisVisitorTest {

    @Test
    public void testMetricsCollection() {
        String code = "class Test {" +
                "  void method() {" +
                "    if (a && b) {" + // branch: 1, binaryCC: 1
                "      for (int i=0; i<10; i++) {" + // branch: 2, loop: 1, maxDepth: 2
                "        while (x || y) {" + // branch: 3, loop: 2, binaryCC: 2, maxDepth: 3
                "          int z = (a > b) ? 1 : 0;" + // branch: 4
                "        }" +
                "      }" +
                "    } else if (c) {" + // branch: 5, maxDepth: 1
                "      do {" + // branch: 6, loop: 3, maxDepth: 2
                "      } while (true);" +
                "    }" +
                "  }" +
                "}";
        
        CompilationUnit cu = StaticJavaParser.parse(code);
        MethodDeclaration method = cu.findFirst(MethodDeclaration.class).get();
        
        AnalysisVisitor visitor = new AnalysisVisitor();
        method.accept(visitor, null);
        
        assertEquals(3, visitor.getLoops(), "Loops count mismatch");
        assertEquals(6, visitor.getBranches(), "Branches count mismatch");
        assertEquals(3, visitor.getMaxDepth(), "Max depth mismatch");
        assertEquals(2, visitor.getBinaryCC(), "Binary CC mismatch");
    }

    @Test
    public void testSwitchAndCatch() {
        String code = "class Test {" +
                "  void method() {" +
                "    switch(x) {" +
                "      case 1: break;" + // branch: 1
                "      case 2: break;" + // branch: 2
                "      default: break;" + // branch: 3
                "    }" +
                "    try {" +
                "    } catch (Exception e) {" + // branch: 4
                "    }" +
                "  }" +
                "}";

        CompilationUnit cu = StaticJavaParser.parse(code);
        MethodDeclaration method = cu.findFirst(MethodDeclaration.class).get();

        AnalysisVisitor visitor = new AnalysisVisitor();
        method.accept(visitor, null);

        assertEquals(4, visitor.getBranches(), "Branches count mismatch in switch/catch");
    }

    @Test
    public void testDeepNesting() {
        String code = "class Test {" +
                "  void method() {" +
                "    if (true) {" + // d: 1
                "      if (true) {" + // d: 2
                "        if (true) {" + // d: 3
                "          if (true) {" + // d: 4
                "          }" +
                "        }" +
                "      }" +
                "    }" +
                "    if (true) {}" + // d: 1
                "  }" +
                "}";

        CompilationUnit cu = StaticJavaParser.parse(code);
        MethodDeclaration method = cu.findFirst(MethodDeclaration.class).get();

        AnalysisVisitor visitor = new AnalysisVisitor();
        method.accept(visitor, null);

        assertEquals(4, visitor.getMaxDepth(), "Max depth mismatch in deep nesting");
    }
}
