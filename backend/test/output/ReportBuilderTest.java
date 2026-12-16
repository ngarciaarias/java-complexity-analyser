package output;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ReportBuilderTest {

    private MethodMetrics method(String name, double score) {
        return new MethodMetrics(name, 10, 0, 1, 1, 1, 2, score);
    }

    private ClassMetrics cls(String name, double classScore, int methodCount) {
        java.util.ArrayList<MethodMetrics> methods = new java.util.ArrayList<>();
        for (int i = 0; i < methodCount; i++) {
            methods.add(method(name + "_m" + i, classScore));
        }
        return new ClassMetrics(name, name + ".java", methods, classScore);
    }

    private RefactoringHint hint(String methodName, HintType type) {
        return new RefactoringHint(methodName, type, "msg", null, "trigger");
    }

    @Test
    void isEmptyShouldReflectWhetherClassesWereAdded() {
        ReportBuilder builder = new ReportBuilder(classes -> 0.0);

        assertTrue(builder.isEmpty());

        builder.addHint(hint("m1", HintType.EXTRACT_METHOD));
        assertTrue(builder.isEmpty()); // current implementation only checks classes

        builder.addClass(cls("A", 0.5, 1));
        assertFalse(builder.isEmpty());
    }

    @Test
    void addClassAndAddHintShouldAccumulateIntoReport() {
        ReportBuilder builder = new ReportBuilder(classes -> 0.75);

        ClassMetrics a = cls("A", 0.5, 2);
        RefactoringHint h = hint("A_m0", HintType.REDUCE_NESTING);

        Report report = builder
                .addClass(a)
                .addHint(h)
                .build();

        assertEquals(1, report.classes().size());
        assertEquals(1, report.hints().size());
        assertEquals(0.75, report.overallScore(), 1e-9);
        assertSame(a, report.classes().get(0));
        assertSame(h, report.hints().get(0));
    }

    @Test
    void addClassesAndAddHintsShouldAccumulateAllItems() {
        ReportBuilder builder = new ReportBuilder(classes -> 1.0);

        ClassMetrics a = cls("A", 0.3, 1);
        ClassMetrics b = cls("B", 0.7, 2);

        RefactoringHint h1 = hint("A_m0", HintType.EXTRACT_METHOD);
        RefactoringHint h2 = hint("B_m1", HintType.SIMPLIFY_CONDITIONALS);

        Report report = builder
                .addClasses(List.of(a, b))
                .addHints(List.of(h1, h2))
                .build();

        assertEquals(2, report.classes().size());
        assertEquals(2, report.hints().size());
        assertEquals(1.0, report.overallScore(), 1e-9);
    }

    @Test
    void buildShouldReturnSnapshotCopies() {
        ReportBuilder builder = new ReportBuilder(classes -> classes.size());

        Report first = builder
                .addClass(cls("A", 0.4, 1))
                .addHint(hint("A_m0", HintType.EXTRACT_METHOD))
                .build();

        builder.addClass(cls("B", 0.8, 2));
        builder.addHint(hint("B_m0", HintType.REDUCE_NESTING));

        Report second = builder.build();

        assertEquals(1, first.classes().size());
        assertEquals(1, first.hints().size());

        assertEquals(2, second.classes().size());
        assertEquals(2, second.hints().size());
    }

    @Test
    void resetShouldClearBuilderState() {
        ReportBuilder builder = new ReportBuilder(classes -> 123.0);

        builder.addClass(cls("A", 0.4, 1));
        builder.addHint(hint("A_m0", HintType.EXTRACT_METHOD));

        assertFalse(builder.isEmpty());

        builder.reset();

        assertTrue(builder.isEmpty());

        Report report = builder.build();
        assertTrue(report.classes().isEmpty());
        assertTrue(report.hints().isEmpty());
        assertEquals(123.0, report.overallScore(), 1e-9);
    }
}