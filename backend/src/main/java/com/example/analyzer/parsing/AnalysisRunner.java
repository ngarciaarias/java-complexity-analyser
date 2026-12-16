package com.example.analyzer.parsing;

import com.example.analyzer.analysis.AnalysisVisitor;
import com.example.analyzer.analysis.DTNode;
import com.example.analyzer.analysis.DominatorTree;
import com.example.analyzer.analysis.ExtractionAnalyzer;
import com.example.analyzer.analysis.MetricEngine;
import com.example.analyzer.analysis.cfg.CFGBuilder;
import com.github.javaparser.ast.NodeList;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.MethodDeclaration;
import com.github.javaparser.ast.body.TypeDeclaration;
import com.example.analyzer.config.AnalysisConfig;
import com.example.analyzer.output.ClassMetrics;
import com.example.analyzer.output.MethodMetrics;
import com.example.analyzer.output.RefactoringHint;
import com.example.analyzer.output.Report;
import com.example.analyzer.output.ReportBuilder;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class AnalysisRunner {

    AnalysisConfig config;
    ReportBuilder reportBuilder;
    SourceParser sourceParser;
    MetricEngine metricEngine;
    ExtractionAnalyzer extractionAnalyzer;

    public AnalysisRunner() {
        this.config = new AnalysisConfig();
        this.metricEngine = new MetricEngine();
        this.extractionAnalyzer = new ExtractionAnalyzer();
        this.reportBuilder = new ReportBuilder(metricEngine::computeOverallScore);
        this.sourceParser = new SourceParser();
    }

    public AnalysisRunner(AnalysisConfig config, ReportBuilder reportBuilder) {
        this.config = config;
        this.reportBuilder = reportBuilder;
        this.metricEngine = new MetricEngine();
        this.extractionAnalyzer = new ExtractionAnalyzer();
        this.sourceParser = new SourceParser();
    }

    public Report run(Path rootDir) {
        List<ParsedFile> files = sourceParser.parse(rootDir);
        for (ParsedFile file : files) {
            analyzeFile(file);
        }
        return reportBuilder.build();
    }

    public void analyzeFile(ParsedFile file){
        NodeList<TypeDeclaration<?>> types = file.compilationUnit().getTypes();

        if (!types.isEmpty()) {
            for (TypeDeclaration typeDecl :  types ) {
                //check that we are only analyzing classes
                if (typeDecl instanceof ClassOrInterfaceDeclaration) {
                    ClassOrInterfaceDeclaration classDecl = (ClassOrInterfaceDeclaration) typeDecl;
                    analyzeClass(classDecl, file.filepath());
                }
            }
        }

    }

    public void analyzeClass(ClassOrInterfaceDeclaration classDecl, Path path) {
        List<MethodMetrics> methodMetricsList = new ArrayList<>();

        // iterate through method declarations and analyze, store results in metrics list
        for (MethodDeclaration methodDecl : classDecl.getMethods()) {
            MethodMetrics metrics = analyzeMethod(methodDecl, path.toString());
            methodMetricsList.add(metrics);
        }
        
        double classScore = metricEngine.computeClassScore(methodMetricsList);
        ClassMetrics classMetrics = new ClassMetrics(
                classDecl.getNameAsString(),
                path.toString(),
                methodMetricsList,
                classScore
        );
        
        reportBuilder.addClass(classMetrics);
    }

    public MethodMetrics analyzeMethod(MethodDeclaration mthdDcl, String filePath) {

        // builds the CFG
        CFGBuilder.CFGResult cfgResult = CFGBuilder.build(mthdDcl);
        // builds dominator tree
        DominatorTree dominatorTree = new DominatorTree(cfgResult.nodes());
        dominatorTree.build();
        AnalysisVisitor visitor = new AnalysisVisitor();
        mthdDcl.accept(visitor, null);

        // calculates lines of code: end line - begin line + 1
        int startLine = mthdDcl.getBegin().map(b -> b.line).orElse(0);
        int loc = mthdDcl.getEnd().map(e -> e.line).orElse(0) - startLine + 1;

        // make metrics object
        MethodMetrics metrics = metricEngine.buildMethodMetrics(
                mthdDcl.getNameAsString(),
                loc,
                visitor.getLoops(),
                visitor.getBranches(),
                visitor.getMaxDepth(),
                cfgResult.edgeCount(),
                cfgResult.nodeCount(),
                startLine, 
                filePath
        );

        // pass metrics and dominator tree to extraction analyzer
        DTNode root = dominatorTree.getRoot();

        System.out.println("=== DOMINATOR TREE DEBUG ===");
        System.out.println("Root exists: " + (root != null));

        if (root != null) {
            System.out.println("Root CFG Node ID: " + root.getCfgNode().getId());
            System.out.println("Root children: " + root.getChildren().size());
            System.out.println("Root subtree size: " + root.getSubtreeSize());
            System.out.println("Root source range: " + root.getSourceRange());
        }

        List<RefactoringHint> hints =
                extractionAnalyzer.analyze(metrics, root);

        System.out.println("Total hints generated: " + hints.size());

        for (RefactoringHint hint : hints) {
            System.out.println(
                hint.hintType() + " | " +
                hint.sourceRange() + " | " +
                hint.triggeringMetric()
            );
}
        //List<RefactoringHint> hints = extractionAnalyzer.analyze(metrics, dominatorTree.getRoot()); //edit this once the dominator tree class is fully implemented
        reportBuilder.addHints(hints);
        
        return metrics;
    }


}
