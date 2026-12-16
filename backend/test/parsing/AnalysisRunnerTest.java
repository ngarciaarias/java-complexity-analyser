package parsing;

import config.AnalysisConfig;
import output.ReportBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import output.Report;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class AnalysisRunnerTest {

    @TempDir
    Path tempDir;

    @Test
    void testRunFullPipeline() throws IOException {
        Path javaFile = tempDir.resolve("TestClass.java");
        Files.writeString(javaFile, 
            "public class TestClass {\n" +
            "    public void method1() {\n" +
            "        for(int i=0; i<10; i++) {\n" +
            "            if(i % 2 == 0) {\n" +
            "                System.out.println(i);\n" +
            "            }\n" +
            "        }\n" +
            "    }\n" +
            "    public void method2() {\n" +
            "        System.out.println(\"Hello\");\n" +
            "    }\n" +
            "}"
        );

        AnalysisRunner runner = new AnalysisRunner();
        Report report = runner.run(tempDir);

        assertNotNull(report);
        assertEquals(1, report.classes().size());
        assertEquals("TestClass", report.classes().get(0).className());
        assertEquals(2, report.classes().get(0).methods().size());
        
        // Method 1 should have some metrics
        var m1 = report.classes().get(0).methods().stream()
                .filter(m -> m.methodName().equals("method1"))
                .findFirst().orElseThrow();
        assertTrue(m1.loops() >= 1);
        assertTrue(m1.branches() >= 1);
        
        // Method 2 should have simpler metrics
        var m2 = report.classes().get(0).methods().stream()
                .filter(m -> m.methodName().equals("method2"))
                .findFirst().orElseThrow();
        assertEquals(0, m2.loops());
        assertEquals(0, m2.branches());
    }

    @Test
    void testFileWithNoClasses() throws IOException {
        Path javaFile = tempDir.resolve("NoClass.java");
        Files.writeString(javaFile, "// This is just a comment file");

        AnalysisRunner runner = new AnalysisRunner();
        Report report = runner.run(tempDir);

        assertNotNull(report);
        assertEquals(0, report.classes().size());
        assertEquals(0.0, report.overallScore());
    }

    @Test
    void testClassWithNoMethods() throws IOException {
        Path javaFile = tempDir.resolve("EmptyClass.java");
        Files.writeString(javaFile, "public class EmptyClass {}");

        AnalysisRunner runner = new AnalysisRunner();
        Report report = runner.run(tempDir);

        assertNotNull(report);
        assertEquals(1, report.classes().size());
        assertEquals("EmptyClass", report.classes().get(0).className());
        assertEquals(0, report.classes().get(0).methods().size());
        assertEquals(0.0, report.classes().get(0).classScore());
    }
    @Test
    void testRunWithCustomConfig() throws IOException {
        Path javaFile = tempDir.resolve("ConfigTest.java");
        Files.writeString(javaFile,
                "public class ConfigTest {\n" +
                        "    public void complexMethod() {\n" +
                        "        if(true) {\n" +
                        "            if(true) {\n" +
                        "                if(true) {\n" +
                        "                    System.out.println(\"Deep\");\n" +
                        "                }\n" +
                        "            }\n" +
                        "        }\n" +
                        "    }\n" +
                        "}"
        );

        AnalysisConfig config = new AnalysisConfig()
                .withNestingDeepThreshold(2) // Lower threshold to trigger hints/different scores
                .withScoringWeights(0.4, 0.4, 0.2);

        ReportBuilder reportBuilder = new ReportBuilder(m -> 100.0); // Fixed score builder

        AnalysisRunner runner = new AnalysisRunner(config, reportBuilder);
        Report report = runner.run(tempDir);

        assertNotNull(report);
        assertEquals(100.0, report.overallScore());
    }
}
