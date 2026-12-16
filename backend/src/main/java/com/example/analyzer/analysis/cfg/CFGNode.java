package com.example.analyzer.analysis.cfg;
import com.github.javaparser.Range;
import com.github.javaparser.ast.stmt.Statement;
import java.util.ArrayList;
import java.util.List;

public class CFGNode {
    private int id;
    private List<CFGNode> parents;
    private List<CFGNode> children;
    private List<Statement> statements;
    private int nestingDepth;
    private Range range;

    public CFGNode(int id, int nestingDepth) {
        this.id = id;
        this.nestingDepth = nestingDepth;
        this.parents = new ArrayList<>();
        this.children = new ArrayList<>();
        this.statements = new ArrayList<>();
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public List<CFGNode> getParents() {
        return parents;
    }

    public void setParents(List<CFGNode> parents) {
        this.parents = parents;
    }

    public List<CFGNode> getChildren() {
        return children;
    }

    public void setChildren(List<CFGNode> children) {
        this.children = children;
    }

    public List<Statement> getStatements() {
        return statements;
    }

    public void setStatements(List<Statement> statements) {
        this.statements = statements;
    }

    public int getNestingDepth() {
        return nestingDepth;
    }

    public void setNestingDepth(int nestingDepth) {
        this.nestingDepth = nestingDepth;
    }

    public Range getRange() {
        return range;
    }

    public void setRange(Range range) {
        this.range = range;
    }
}
