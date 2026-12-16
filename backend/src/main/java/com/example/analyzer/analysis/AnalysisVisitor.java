package com.example.analyzer.analysis;
import com.github.javaparser.ast.stmt.*;
import com.github.javaparser.ast.expr.*;
import com.github.javaparser.ast.visitor.VoidVisitorAdapter;

public class AnalysisVisitor extends VoidVisitorAdapter<Void> {
    private int loops = 0;
    private int branches = 0;
    private int maxDepth = 0;
    private int currentDepth = 0;
    private int binaryCC = 0;

    @Override
    public void visit(IfStmt n, Void arg) {
        branches++;
        enterBlock();
        super.visit(n, arg);
        exitBlock();
    }

    @Override
    public void visit(ForStmt n, Void arg) {
        loops++;
        branches++;
        enterBlock();
        super.visit(n, arg);
        exitBlock();
    }

    @Override
    public void visit(ForEachStmt n, Void arg) {
        loops++;
        branches++;
        enterBlock();
        super.visit(n, arg);
        exitBlock();
    }

    @Override
    public void visit(WhileStmt n, Void arg) {
        loops++;
        branches++;
        enterBlock();
        super.visit(n, arg);
        exitBlock();
    }

    @Override
    public void visit(DoStmt n, Void arg) {
        loops++;
        branches++;
        enterBlock();
        super.visit(n, arg);
        exitBlock();
    }

    @Override
    public void visit(SwitchEntry n, Void arg) {
        // Each case/default is a branch
        branches++;
        super.visit(n, arg);
    }

    @Override
    public void visit(CatchClause n, Void arg) {
        branches++;
        enterBlock();
        super.visit(n, arg);
        exitBlock();
    }

    @Override
    public void visit(ConditionalExpr n, Void arg) {
        branches++;
        super.visit(n, arg);
    }

    @Override
    public void visit(BinaryExpr n, Void arg) {
        if (n.getOperator() == BinaryExpr.Operator.AND || n.getOperator() == BinaryExpr.Operator.OR) {
            binaryCC++;
        }
        super.visit(n, arg);
    }

    private void enterBlock() {
        currentDepth++;
        if (currentDepth > maxDepth) {
            maxDepth = currentDepth;
        }
    }

    private void exitBlock() {
        currentDepth--;
    }

    public int getLoops() {
        return loops;
    }

    public int getBranches() {
        return branches;
    }

    public int getMaxDepth() {
        return maxDepth;
    }

    public int getBinaryCC() {
        return binaryCC;
    }
}
