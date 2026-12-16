package output;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ReportTest {

    private MethodMetrics method(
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

    private RefactoringHint hint(String methodName, HintType type, String trigger) {
        return new RefactoringHint(methodName, type, "msg", null, trigger);
    }

    @Test
    void findClassShouldReturnMatchingClassOrNull() {
        ClassMetrics a = new ClassMetrics(
                "A",
                "A.java",
                List.of(method("m1", 10, 0, 1, 1, 1, 2, 0.2)),
                0.2
        );

        ClassMetrics b = new ClassMetrics(
                "B",
                "B.java",
                List.of(method("m2", 20, 1, 2, 2, 3, 4, 0.5)),
                0.5
        );

        Report report = new Report(List.of(a, b), List.of(), 0.4);

        assertSame(a, report.findClass("A"));
        assertSame(b, report.findClass("B"));
        assertNull(report.findClass("C"));
    }

    @Test
    void hintsForMethodShouldFilterByMethodName() {
        RefactoringHint h1 = hint("foo", HintType.EXTRACT_METHOD, "loops=3");
        RefactoringHint h2 = hint("foo", HintType.REDUCE_NESTING, "depth=4");
        RefactoringHint h3 = hint("bar", HintType.SIMPLIFY_CONDITIONALS, "branches=5");

        Report report = new Report(List.of(), List.of(h1, h2, h3), 0.0);

        List<RefactoringHint> result = report.hintsForMethod("foo");

        assertEquals(2, result.size());
        assertTrue(result.contains(h1));
        assertTrue(result.contains(h2));
        assertFalse(result.contains(h3));
    }

    @Test
    void hintsOfTypeShouldFilterByHintType() {
        RefactoringHint h1 = hint("foo", HintType.EXTRACT_METHOD, "loops=3");
        RefactoringHint h2 = hint("foo", HintType.REDUCE_NESTING, "depth=4");
        RefactoringHint h3 = hint("bar", HintType.EXTRACT_METHOD, "subgraphCC=4");

        Report report = new Report(List.of(), List.of(h1, h2, h3), 0.0);

        List<RefactoringHint> result = report.hintsOfType(HintType.EXTRACT_METHOD);

        assertEquals(2, result.size());
        assertTrue(result.contains(h1));
        assertTrue(result.contains(h3));
        assertFalse(result.contains(h2));
    }

    @Test
    void totalMethodsShouldSumMethodsAcrossClasses() {
        ClassMetrics a = new ClassMetrics(
                "A",
                "A.java",
                List.of(
                        method("m1", 10, 0, 1, 1, 1, 2, 0.2),
                        method("m2", 12, 0, 1, 1, 1, 2, 0.3)
                ),
                0.25
        );

        ClassMetrics b = new ClassMetrics(
                "B",
                "B.java",
                List.of(
                        method("m3", 20, 1, 2, 2, 3, 4, 0.5)
                ),
                0.5
        );

        Report report = new Report(List.of(a, b), List.of(), 0.4);

        assertEquals(3, report.totalMethods());
    }

    @Test
    void classesByComplexityShouldSortDescending() {
        ClassMetrics low = new ClassMetrics("Low", "Low.java", List.of(), 0.2);
        ClassMetrics high = new ClassMetrics("High", "High.java", List.of(), 0.9);
        ClassMetrics mid = new ClassMetrics("Mid", "Mid.java", List.of(), 0.5);

        Report report = new Report(List.of(low, high, mid), List.of(), 0.0);

        List<ClassMetrics> sorted = report.classesByComplexity();

        assertEquals("High", sorted.get(0).className());
        assertEquals("Mid", sorted.get(1).className());
        assertEquals("Low", sorted.get(2).className());
    }
}